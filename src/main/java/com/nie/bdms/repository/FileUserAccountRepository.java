package com.nie.bdms.repository;

import com.nie.bdms.model.UserAccount;
import com.nie.bdms.model.UserRole;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe, CSV-backed repository for {@link UserAccount} credentials and role bindings.
 */
public class FileUserAccountRepository implements Repository<UserAccount, String> {
    private static final String HEADER =
            "id,role,username,fullName,phoneNumber,passwordHash,linkedDonorId,hospitalName,city,createdAt";

    private final Path filePath;
    private final Map<String, UserAccount> store = new LinkedHashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public FileUserAccountRepository(Path dataDir) {
        this.filePath = dataDir.resolve("users.csv");
        loadFromDisk();
    }

    @Override
    public UserAccount save(UserAccount account) {
        lock.writeLock().lock();
        try {
            store.put(account.getId(), account);
            persistToDisk();
            return account;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public Optional<UserAccount> findById(String id) {
        lock.readLock().lock();
        try {
            return Optional.ofNullable(store.get(id));
        } finally {
            lock.readLock().unlock();
        }
    }

    public Optional<UserAccount> findByRoleAndIdentifier(UserRole role, String identifier) {
        if (role == null || identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }
        String norm = identifier.trim();
        String normDigits = norm.replaceAll("[\\s-]", "");
        lock.readLock().lock();
        try {
            return store.values().stream()
                    .filter(u -> u.getRole() == role)
                    .filter(u -> u.getUsername().equalsIgnoreCase(norm)
                            || (!u.getPhoneNumber().isBlank() && u.getPhoneNumber().equals(normDigits))
                            || (!u.getLinkedDonorId().isBlank() && u.getLinkedDonorId().equalsIgnoreCase(norm)))
                    .findFirst();
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public List<UserAccount> findAll() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(store.values());
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public boolean deleteById(String id) {
        lock.writeLock().lock();
        try {
            UserAccount removed = store.remove(id);
            if (removed != null) {
                persistToDisk();
                return true;
            }
            return false;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public long count() {
        lock.readLock().lock();
        try {
            return store.size();
        } finally {
            lock.readLock().unlock();
        }
    }

    private void loadFromDisk() {
        lock.writeLock().lock();
        try {
            if (!Files.exists(filePath)) {
                return;
            }
            List<String> lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i).trim();
                if (line.isEmpty()) {
                    continue;
                }
                List<String> cols = CsvPersistenceHelper.parseCsvLine(line);
                if (cols.size() < 10) {
                    continue;
                }
                UserAccount account = new UserAccount(
                        cols.get(0),
                        UserRole.valueOf(cols.get(1)),
                        cols.get(2),
                        cols.get(3),
                        cols.get(4),
                        cols.get(5),
                        cols.get(6),
                        cols.get(7),
                        cols.get(8),
                        LocalDateTime.parse(cols.get(9))
                );
                store.put(account.getId(), account);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load user accounts from " + filePath, ex);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void persistToDisk() {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (UserAccount u : store.values()) {
            lines.add(CsvPersistenceHelper.toCsvLine(List.of(
                    u.getId(),
                    u.getRole().name(),
                    u.getUsername(),
                    u.getFullName(),
                    u.getPhoneNumber(),
                    u.getPasswordHash(),
                    u.getLinkedDonorId(),
                    u.getHospitalName(),
                    u.getCity(),
                    u.getCreatedAt().toString()
            )));
        }
        try {
            CsvPersistenceHelper.writeAllLinesAtomic(filePath, lines);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist user accounts to " + filePath, ex);
        }
    }
}
