package com.nie.bdms.repository;

import com.nie.bdms.model.BloodGroup;
import com.nie.bdms.model.Donor;
import com.nie.bdms.model.DonorStatus;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe, CSV-backed repository for {@link Donor} entities.
 */
public class FileDonorRepository implements Repository<Donor, String> {
    private static final String HEADER =
            "id,fullName,phoneNumber,email,city,locality,bloodGroup,age,status,lastDonationDate,verified,totalDonations,createdAt,updatedAt";

    private final Path filePath;
    private final Map<String, Donor> store = new LinkedHashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public FileDonorRepository(Path dataDir) {
        this.filePath = dataDir.resolve("donors.csv");
        loadFromDisk();
    }

    @Override
    public Donor save(Donor donor) {
        lock.writeLock().lock();
        try {
            Donor previous = store.put(donor.getId(), donor);
            try {
                persistToDisk();
            } catch (IllegalStateException ex) {
                if (previous == null) {
                    store.remove(donor.getId());
                } else {
                    store.put(donor.getId(), previous);
                }
                throw ex;
            }
            return donor;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public Optional<Donor> findById(String id) {
        lock.readLock().lock();
        try {
            return Optional.ofNullable(store.get(id));
        } finally {
            lock.readLock().unlock();
        }
    }

    public Optional<Donor> findByPhone(String phoneNumber) {
        lock.readLock().lock();
        try {
            return store.values().stream()
                    .filter(d -> d.getPhoneNumber().equals(phoneNumber))
                    .findFirst();
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public List<Donor> findAll() {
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
            Donor removed = store.remove(id);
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
                if (cols.size() < 14) {
                    continue;
                }
                LocalDate lastDonation = cols.get(9).isBlank() ? null : LocalDate.parse(cols.get(9));
                Donor donor = new Donor(
                        cols.get(0),
                        cols.get(1),
                        cols.get(2),
                        cols.get(3),
                        cols.get(4),
                        cols.get(5),
                        BloodGroup.valueOf(cols.get(6)),
                        Integer.parseInt(cols.get(7)),
                        DonorStatus.valueOf(cols.get(8)),
                        lastDonation,
                        Boolean.parseBoolean(cols.get(10)),
                        Integer.parseInt(cols.get(11)),
                        LocalDateTime.parse(cols.get(12)),
                        LocalDateTime.parse(cols.get(13))
                );
                store.put(donor.getId(), donor);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load donor data from " + filePath, ex);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void persistToDisk() {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Donor d : store.values()) {
            lines.add(CsvPersistenceHelper.toCsvLine(List.of(
                    d.getId(),
                    d.getFullName(),
                    d.getPhoneNumber(),
                    d.getEmail() == null ? "" : d.getEmail(),
                    d.getCity(),
                    d.getLocality() == null ? "" : d.getLocality(),
                    d.getBloodGroup().name(),
                    String.valueOf(d.getAge()),
                    d.getStatus().name(),
                    d.getLastDonationDate() == null ? "" : d.getLastDonationDate().toString(),
                    String.valueOf(d.isVerified()),
                    String.valueOf(d.getTotalDonations()),
                    d.getCreatedAt().toString(),
                    d.getUpdatedAt().toString()
            )));
        }
        try {
            CsvPersistenceHelper.writeAllLinesAtomic(filePath, lines);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist donor data to " + filePath, ex);
        }
    }
}
