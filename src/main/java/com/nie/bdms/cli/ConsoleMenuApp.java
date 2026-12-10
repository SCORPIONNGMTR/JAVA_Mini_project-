package com.nie.bdms.cli;

import com.nie.bdms.exception.BdmsException;
import com.nie.bdms.model.BloodGroup;
import com.nie.bdms.model.BloodRequest;
import com.nie.bdms.model.DashboardStats;
import com.nie.bdms.model.Donor;
import com.nie.bdms.model.DonorStatus;
import com.nie.bdms.model.RequestStatus;
import com.nie.bdms.model.UrgencyLevel;
import com.nie.bdms.service.AuthService;
import com.nie.bdms.service.BloodDonationService;
import com.nie.bdms.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

/**
 * Interactive Java Console Menu for terminal-based demonstration and viva evaluation.
 * Provides full access to all 5 project objectives directly from the command line.
 */
public class ConsoleMenuApp {
    private final BloodDonationService service;
    private final AuthService authService;

    public ConsoleMenuApp(BloodDonationService service, AuthService authService) {
        this.service = service;
        this.authService = authService;
    }

    public void runInteractiveLoop() {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            printMainMenu();
            if (!scanner.hasNextLine()) {
                break;
            }
            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> registerDonorFlow(scanner);
                    case "2" -> updateDonorStatusFlow(scanner);
                    case "3" -> searchDonorsFlow(scanner);
                    case "4" -> submitRequestFlow(scanner);
                    case "5" -> trackRequestFlow(scanner);
                    case "6" -> adminDashboardFlow(scanner);
                    case "0" -> running = false;
                    default -> System.out.println("Invalid option. Please enter 0-6.");
                }
            } catch (BdmsException ex) {
                System.out.println("[Error] " + ex.getMessage());
            } catch (Exception ex) {
                System.out.println("[Unexpected Error] " + ex.getMessage());
            }
        }
        System.out.println("Exiting console menu.");
    }

    private void printMainMenu() {
        System.out.println("\n============================================================");
        System.out.println("  BLOOD DONATION MANAGEMENT SYSTEM (BDMS) - JAVA CONSOLE");
        System.out.println("  NIE Mysuru | Dept. of CSE | Experiential Learning Phase 1");
        System.out.println("============================================================");
        System.out.println("  1. Register New Donor");
        System.out.println("  2. Update Donor Availability / Profile");
        System.out.println("  3. Search Donors (Blood Group + Location)");
        System.out.println("  4. Submit Blood Request");
        System.out.println("  5. Track Blood Request");
        System.out.println("  6. Administrator Dashboard & Actions");
        System.out.println("  0. Exit");
        System.out.print("Enter choice: ");
    }

    private void registerDonorFlow(Scanner scanner) {
        System.out.println("\n--- Donor Registration ---");
        System.out.print("Full Name: ");
        String name = scanner.nextLine();
        System.out.print("10-digit Phone Number: ");
        String phone = scanner.nextLine();
        System.out.print("Email (optional): ");
        String email = scanner.nextLine();
        System.out.print("City (e.g. Mysuru): ");
        String city = scanner.nextLine();
        System.out.print("Locality / Area: ");
        String locality = scanner.nextLine();
        System.out.print("Blood Group (O-, O+, A-, A+, B-, B+, AB-, AB+): ");
        BloodGroup bg = BloodGroup.fromString(scanner.nextLine());
        System.out.print("Age (18-65): ");
        int age = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("Last Donation Date YYYY-MM-DD (or press Enter if never): ");
        LocalDate lastDonation = ValidationUtil.parseOptionalDate(scanner.nextLine(), "Last donation date");

        Donor saved = service.registerDonor(name, phone, email, city, locality, bg, age, lastDonation);
        System.out.println("Registered Donor ID: " + saved.getId()
                + " | Blood Group: " + saved.getBloodGroup().getLabel()
                + " | Status: " + saved.getStatus().getDisplayName());
    }

    private void updateDonorStatusFlow(Scanner scanner) {
        System.out.println("\n--- Update Donor Status ---");
        System.out.print("Enter Donor ID (e.g. DNR-1001) or Phone Number: ");
        String query = scanner.nextLine();
        Donor donor = service.findDonorByIdOrPhone(query);
        System.out.println("Found: " + donor.getFullName() + " [" + donor.getBloodGroup().getLabel()
                + "] | Current Status: " + donor.getStatus().getDisplayName());

        System.out.print("New Status (AVAILABLE / UNAVAILABLE / RECENTLY_DONATED, Enter to keep): ");
        String statusInput = scanner.nextLine().trim();
        DonorStatus newStatus = statusInput.isEmpty() ? null : DonorStatus.fromString(statusInput);

        System.out.print("New City (Enter to keep '" + donor.getCity() + "'): ");
        String city = scanner.nextLine().trim();
        System.out.print("New Locality (Enter to keep '" + donor.getLocality() + "'): ");
        String locality = scanner.nextLine().trim();
        System.out.print("Record Donation Date YYYY-MM-DD (Enter to skip): ");
        LocalDate newDate = ValidationUtil.parseOptionalDate(scanner.nextLine(), "Donation date");

        Donor updated = service.updateDonorStatusAndProfile(
                donor.getId(),
                newStatus,
                city.isEmpty() ? null : city,
                locality.isEmpty() ? null : locality,
                newDate
        );
        System.out.println("Updated -> Status: " + updated.getStatus().getDisplayName()
                + " | Location: " + updated.getFormattedLocation()
                + " | Next Eligible: " + updated.getNextEligibleDate());
    }

    private void searchDonorsFlow(Scanner scanner) {
        System.out.println("\n--- Search Donors ---");
        System.out.print("Blood Group (e.g. A+, O-, or Enter for ALL): ");
        String bgInput = scanner.nextLine().trim();
        BloodGroup bg = bgInput.isEmpty() ? null : BloodGroup.fromString(bgInput);
        System.out.print("City or Locality (Enter for all locations): ");
        String loc = scanner.nextLine();
        System.out.print("Include medically compatible blood groups? (y/n, default y): ");
        boolean compatible = !scanner.nextLine().trim().equalsIgnoreCase("n");
        System.out.print("Only ready-to-donate donors? (y/n, default y): ");
        boolean readyOnly = !scanner.nextLine().trim().equalsIgnoreCase("n");

        List<Donor> results = service.searchDonors(bg, loc, compatible, readyOnly);
        System.out.println("\nFound " + results.size() + " matching donor(s):");
        System.out.printf("%-10s %-22s %-6s %-26s %-12s %-18s%n",
                "ID", "Name", "Group", "Location", "Phone", "Status");
        System.out.println("-".repeat(98));
        for (Donor d : results) {
            System.out.printf("%-10s %-22s %-6s %-26s %-12s %-18s%n",
                    d.getId(),
                    truncate(d.getFullName(), 21),
                    d.getBloodGroup().getLabel(),
                    truncate(d.getFormattedLocation(), 25),
                    d.getPhoneNumber(),
                    d.getStatus().getDisplayName());
        }
    }

    private void submitRequestFlow(Scanner scanner) {
        System.out.println("\n--- Submit Online Blood Request ---");
        System.out.print("Patient Name: ");
        String patient = scanner.nextLine();
        System.out.print("Required Blood Group: ");
        BloodGroup bg = BloodGroup.fromString(scanner.nextLine());
        System.out.print("Units Required (1-10): ");
        int units = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("Hospital Name: ");
        String hospital = scanner.nextLine();
        System.out.print("City: ");
        String city = scanner.nextLine();
        System.out.print("Locality: ");
        String locality = scanner.nextLine();
        System.out.print("Contact Phone: ");
        String phone = scanner.nextLine();
        System.out.print("Requester Name: ");
        String requester = scanner.nextLine();
        System.out.print("Urgency (CRITICAL / HIGH / NORMAL): ");
        UrgencyLevel urgency = UrgencyLevel.fromString(scanner.nextLine());
        System.out.print("Notes (optional): ");
        String notes = scanner.nextLine();

        BloodRequest req = service.submitBloodRequest(
                patient, bg, units, hospital, city, locality, phone, requester, urgency, notes
        );
        System.out.println("\nRequest Submitted! Tracking Code: " + req.getTrackingCode());
        List<Donor> suggested = service.searchDonors(bg, city, true, true);
        System.out.println("Compatible Ready Donors in " + city + ": " + suggested.size());
        suggested.stream().limit(3).forEach(d ->
                System.out.println("  -> " + d.getFullName() + " [" + d.getBloodGroup().getLabel()
                        + "] | " + d.getFormattedLocation() + " | Ph: " + d.getPhoneNumber()));
    }

    private void trackRequestFlow(Scanner scanner) {
        System.out.println("\n--- Track Blood Request ---");
        System.out.print("Enter Tracking Code (e.g. BDMS-1001): ");
        BloodRequest req = service.trackByCode(scanner.nextLine());
        System.out.println("Tracking Code : " + req.getTrackingCode());
        System.out.println("Patient       : " + req.getPatientName() + " (" + req.getRequiredBloodGroup().getLabel()
                + ", " + req.getUnitsRequired() + " unit(s))");
        System.out.println("Hospital      : " + req.getHospitalName() + ", " + req.getCity());
        System.out.println("Urgency/Status: " + req.getUrgency().name() + " / " + req.getStatus().getDisplayName());
        if (req.getAssignedDonorName() != null && !req.getAssignedDonorName().isBlank()) {
            System.out.println("Matched Donor : " + req.getAssignedDonorName());
        }
        System.out.println("Timeline:");
        req.getTimeline().forEach(ev -> System.out.println("  * " + ev));
    }

    private void adminDashboardFlow(Scanner scanner) {
        System.out.println("\n--- Administrator Login ---");
        System.out.print("Username: ");
        String user = scanner.nextLine();
        System.out.print("Password: ");
        String pass = scanner.nextLine();
        String token = authService.login(user, pass);
        authService.requireValidAdmin(token);

        DashboardStats stats = service.getDashboardStats();
        System.out.println("\n=== ADMIN DASHBOARD SUMMARY ===");
        System.out.println("Total Donors     : " + stats.totalDonors()
                + " (Available: " + stats.availableDonors()
                + ", Eligible: " + stats.eligibleDonors()
                + ", Verified: " + stats.verifiedDonors() + ")");
        System.out.println("Blood Requests   : " + stats.totalRequests()
                + " (Pending: " + stats.pendingRequests()
                + ", Critical Active: " + stats.activeCriticalRequests()
                + ", Fulfilled: " + stats.fulfilledRequests() + ")");
        System.out.println("Total Units Saved: " + stats.totalUnitsDonated());
        System.out.println("Ready Donors by Group: " + stats.availableDonorsByBloodGroup());

        System.out.println("\nActive Requests:");
        service.listAllRequests().forEach(r ->
                System.out.printf("  [%s] %s | %s (%d u) | %s | %s%n",
                        r.getTrackingCode(), r.getUrgency(), r.getRequiredBloodGroup().getLabel(),
                        r.getUnitsRequired(), r.getHospitalName(), r.getStatus().getDisplayName())
        );

        System.out.print("\nAction: (1) Assign Donor  (2) Update Request Status  (3) Verify Donor  (Enter) Back: ");
        String action = scanner.nextLine().trim();
        switch (action) {
            case "1" -> {
                System.out.print("Request Tracking Code (e.g. BDMS-1001): ");
                String code = scanner.nextLine();
                System.out.print("Donor ID (e.g. DNR-1004): ");
                String donorId = scanner.nextLine();
                BloodRequest updated = service.assignDonorToRequest(code, donorId);
                System.out.println("Matched " + updated.getAssignedDonorName() + " to " + updated.getTrackingCode());
            }
            case "2" -> {
                System.out.print("Request Tracking Code: ");
                String code = scanner.nextLine();
                System.out.print("New Status (APPROVED / FULFILLED / CANCELLED): ");
                RequestStatus status = RequestStatus.fromString(scanner.nextLine());
                System.out.print("Admin Note: ");
                String note = scanner.nextLine();
                BloodRequest updated = service.updateRequestStatus(code, status, note);
                System.out.println("Updated " + updated.getTrackingCode() + " -> " + updated.getStatus().getDisplayName());
            }
            case "3" -> {
                System.out.print("Donor ID: ");
                String donorId = scanner.nextLine();
                Donor updated = service.setDonorVerified(donorId, true);
                System.out.println("Verified donor: " + updated.getFullName());
            }
            default -> {
                // Return to main menu
            }
        }
        authService.logout(token);
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
