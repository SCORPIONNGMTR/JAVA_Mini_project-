package com.nie.bdms;

import com.nie.bdms.cli.ConsoleMenuApp;
import com.nie.bdms.repository.FileDonationRecordRepository;
import com.nie.bdms.repository.FileDonorRepository;
import com.nie.bdms.repository.FileRequestRepository;
import com.nie.bdms.repository.FileUserAccountRepository;
import com.nie.bdms.service.AuthService;
import com.nie.bdms.service.BloodDonationService;
import com.nie.bdms.service.DonorMatchingService;
import com.nie.bdms.service.SeedDataService;
import com.nie.bdms.web.BdmsHttpServer;

import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

/**
 * Main entry point for the Blood Donation Management System (BDMS).
 * Supports running the embedded Java HTTP Server (--web), the Java Console Menu (--cli),
 * or both simultaneously (default when interactive).
 */
public class Main {
    public static void main(String[] args) throws Exception {
        Path dataDir = Path.of(System.getProperty("bdms.dataDir", "data"));
        Files.createDirectories(dataDir);
        // The CSV repositories keep in-memory snapshots, so only one process may use them.
        try (FileChannel lockFile = FileChannel.open(dataDir.resolve(".bdms.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock dataLock = lockFile.tryLock()) {
            if (dataLock == null) {
                System.err.println("BDMS already uses this data directory: " + dataDir.toAbsolutePath());
                System.err.println("Stop the other BDMS instance before opening the same data directory.");
                System.exit(1);
            }
            run(args, dataDir);
        }
    }

    private static void run(String[] args, Path dataDir) throws Exception {
        boolean cliOnly = Arrays.asList(args).contains("--cli");
        boolean webOnly = Arrays.asList(args).contains("--web");
        int port = resolvePort(args);

        FileDonorRepository donorRepo = new FileDonorRepository(dataDir);
        FileRequestRepository requestRepo = new FileRequestRepository(dataDir);
        FileDonationRecordRepository donationRepo = new FileDonationRecordRepository(dataDir);
        FileUserAccountRepository userRepo = new FileUserAccountRepository(dataDir);

        new SeedDataService(donorRepo, requestRepo, donationRepo).seedIfEmpty();

        DonorMatchingService matchingService = new DonorMatchingService();
        BloodDonationService service = new BloodDonationService(donorRepo, requestRepo, donationRepo, matchingService);
        AuthService authService = new AuthService(userRepo, donorRepo);
        authService.seedDefaultAccountsIfEmpty();

        if (cliOnly) {
            new ConsoleMenuApp(service, authService).runInteractiveLoop();
            return;
        }

        Path staticRoot = Path.of("src/main/resources/web");
        BdmsHttpServer httpServer = new BdmsHttpServer(port, service, authService, staticRoot);
        httpServer.start();

        int boundPort = httpServer.getPort();
        System.out.println("==============================================================");
        System.out.println("  Blood Donation Management System (BDMS) - Java Server Live");
        System.out.println("  NIE Mysuru | Dept. of CSE | Experiential Learning Phase 1");
        System.out.println("  Web App & Dashboard : http://localhost:" + boundPort);
        System.out.println("  Admin Demo Login    : admin / nie2026");
        System.out.println("  Data Directory      : " + dataDir.toAbsolutePath());
        System.out.println("==============================================================");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            httpServer.stop();
            System.out.println("\nBDMS HTTP server stopped.");
        }));

        if (webOnly || System.console() == null) {
            // Keep server alive when launched in non-interactive/background mode or --web
            Thread.currentThread().join();
        } else {
            new ConsoleMenuApp(service, authService).runInteractiveLoop();
            httpServer.stop();
        }
    }

    private static int resolvePort(String[] args) {
        for (String arg : args) {
            if (arg.startsWith("--port=")) {
                return Integer.parseInt(arg.substring("--port=".length()));
            }
        }
        String envPort = System.getenv("BDMS_PORT");
        if (envPort != null && !envPort.isBlank()) {
            return Integer.parseInt(envPort.trim());
        }
        return 8080;
    }
}
