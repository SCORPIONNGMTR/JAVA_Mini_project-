package com.nie.bdms.repository;

import com.nie.bdms.model.BloodGroup;
import com.nie.bdms.model.BloodRequest;
import com.nie.bdms.model.RequestStatus;
import com.nie.bdms.model.UrgencyLevel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe, CSV-backed repository for {@link BloodRequest} entities.
 */
public class FileRequestRepository implements Repository<BloodRequest, String> {
    private static final String HEADER =
            "id,trackingCode,patientName,requiredBloodGroup,unitsRequired,hospitalName,city,locality,contactPhone,requesterName,urgency,status,assignedDonorId,assignedDonorName,notes,createdAt,updatedAt,timeline,latitude,longitude";
    private static final String TIMELINE_SEP = " || ";

    private final Path filePath;
    private final Map<String, BloodRequest> store = new LinkedHashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public FileRequestRepository(Path dataDir) {
        this.filePath = dataDir.resolve("requests.csv");
        loadFromDisk();
    }

    @Override
    public BloodRequest save(BloodRequest request) {
        lock.writeLock().lock();
        try {
            store.put(request.getId(), request);
            persistToDisk();
            return request;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public Optional<BloodRequest> findById(String id) {
        lock.readLock().lock();
        try {
            return Optional.ofNullable(store.get(id));
        } finally {
            lock.readLock().unlock();
        }
    }

    public Optional<BloodRequest> findByTrackingCode(String trackingCode) {
        if (trackingCode == null) {
            return Optional.empty();
        }
        lock.readLock().lock();
        try {
            return store.values().stream()
                    .filter(r -> r.getTrackingCode().equalsIgnoreCase(trackingCode.trim()))
                    .findFirst();
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<BloodRequest> findByContactPhone(String phone) {
        lock.readLock().lock();
        try {
            return store.values().stream()
                    .filter(r -> r.getContactPhone().equals(phone))
                    .toList();
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public List<BloodRequest> findAll() {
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
            BloodRequest removed = store.remove(id);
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
                if (cols.size() < 18) {
                    continue;
                }
                List<String> timeline = cols.get(17).isBlank()
                        ? List.of()
                        : Arrays.stream(cols.get(17).split("\\s*\\|\\|\\s*"))
                        .filter(s -> !s.isBlank())
                        .toList();
                Double lat = (cols.size() >= 20 && !cols.get(18).isBlank()) ? parseOptionalDouble(cols.get(18)) : null;
                Double lng = (cols.size() >= 20 && !cols.get(19).isBlank()) ? parseOptionalDouble(cols.get(19)) : null;
                BloodRequest req = new BloodRequest(
                        cols.get(0),
                        cols.get(1),
                        cols.get(2),
                        BloodGroup.valueOf(cols.get(3)),
                        Integer.parseInt(cols.get(4)),
                        cols.get(5),
                        cols.get(6),
                        cols.get(7),
                        cols.get(8),
                        cols.get(9),
                        UrgencyLevel.valueOf(cols.get(10)),
                        RequestStatus.valueOf(cols.get(11)),
                        cols.get(12).isBlank() ? null : cols.get(12),
                        cols.get(13).isBlank() ? null : cols.get(13),
                        cols.get(14),
                        LocalDateTime.parse(cols.get(15)),
                        LocalDateTime.parse(cols.get(16)),
                        timeline,
                        lat,
                        lng
                );
                store.put(req.getId(), req);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load blood requests from " + filePath, ex);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void persistToDisk() {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (BloodRequest r : store.values()) {
            String timelineJoined = String.join(TIMELINE_SEP, r.getTimeline()).replace("\n", " ");
            lines.add(CsvPersistenceHelper.toCsvLine(List.of(
                    r.getId(),
                    r.getTrackingCode(),
                    r.getPatientName(),
                    r.getRequiredBloodGroup().name(),
                    String.valueOf(r.getUnitsRequired()),
                    r.getHospitalName(),
                    r.getCity(),
                    r.getLocality() == null ? "" : r.getLocality(),
                    r.getContactPhone(),
                    r.getRequesterName(),
                    r.getUrgency().name(),
                    r.getStatus().name(),
                    r.getAssignedDonorId() == null ? "" : r.getAssignedDonorId(),
                    r.getAssignedDonorName() == null ? "" : r.getAssignedDonorName(),
                    r.getNotes() == null ? "" : r.getNotes(),
                    r.getCreatedAt().toString(),
                    r.getUpdatedAt().toString(),
                    timelineJoined,
                    r.getLatitude() == null ? "" : String.valueOf(r.getLatitude()),
                    r.getLongitude() == null ? "" : String.valueOf(r.getLongitude())
            )));
        }
        try {
            CsvPersistenceHelper.writeAllLinesAtomic(filePath, lines);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist blood requests to " + filePath, ex);
        }
    }

    private static Double parseOptionalDouble(String raw) {
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
