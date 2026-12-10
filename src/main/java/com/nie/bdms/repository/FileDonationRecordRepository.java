package com.nie.bdms.repository;

import com.nie.bdms.model.BloodGroup;
import com.nie.bdms.model.DonationRecord;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe, CSV-backed repository for completed {@link DonationRecord} entries.
 */
public class FileDonationRecordRepository implements Repository<DonationRecord, String> {
    private static final String HEADER =
            "id,donorId,donorName,requestId,trackingCode,bloodGroup,unitsDonated,hospitalName,city,donationDate";

    private final Path filePath;
    private final Map<String, DonationRecord> store = new LinkedHashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public FileDonationRecordRepository(Path dataDir) {
        this.filePath = dataDir.resolve("donations.csv");
        loadFromDisk();
    }

    @Override
    public DonationRecord save(DonationRecord record) {
        lock.writeLock().lock();
        try {
            store.put(record.id(), record);
            persistToDisk();
            return record;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public Optional<DonationRecord> findById(String id) {
        lock.readLock().lock();
        try {
            return Optional.ofNullable(store.get(id));
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public List<DonationRecord> findAll() {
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
            DonationRecord removed = store.remove(id);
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
                DonationRecord record = new DonationRecord(
                        cols.get(0),
                        cols.get(1),
                        cols.get(2),
                        cols.get(3),
                        cols.get(4),
                        BloodGroup.valueOf(cols.get(5)),
                        Integer.parseInt(cols.get(6)),
                        cols.get(7),
                        cols.get(8),
                        LocalDate.parse(cols.get(9))
                );
                store.put(record.id(), record);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load donation history from " + filePath, ex);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void persistToDisk() {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (DonationRecord r : store.values()) {
            lines.add(CsvPersistenceHelper.toCsvLine(List.of(
                    r.id(),
                    r.donorId(),
                    r.donorName(),
                    r.requestId(),
                    r.trackingCode(),
                    r.bloodGroup().name(),
                    String.valueOf(r.unitsDonated()),
                    r.hospitalName(),
                    r.city(),
                    r.donationDate().toString()
            )));
        }
        try {
            CsvPersistenceHelper.writeAllLinesAtomic(filePath, lines);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist donation history to " + filePath, ex);
        }
    }
}
