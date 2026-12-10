package com.nie.bdms.service;

import com.nie.bdms.exception.DuplicateDonorException;
import com.nie.bdms.exception.EntityNotFoundException;
import com.nie.bdms.exception.ValidationException;
import com.nie.bdms.model.BloodGroup;
import com.nie.bdms.model.BloodRequest;
import com.nie.bdms.model.DashboardStats;
import com.nie.bdms.model.DonationRecord;
import com.nie.bdms.model.Donor;
import com.nie.bdms.model.DonorStatus;
import com.nie.bdms.model.RequestStatus;
import com.nie.bdms.model.UrgencyLevel;
import com.nie.bdms.repository.FileDonationRecordRepository;
import com.nie.bdms.repository.FileDonorRepository;
import com.nie.bdms.repository.FileRequestRepository;
import com.nie.bdms.util.LocationResolver;
import com.nie.bdms.util.ValidationUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Core application service implementing donor registration, status maintenance,
 * location/blood-group search, online request submission & tracking, and admin operations.
 */
public class BloodDonationService {
    private final FileDonorRepository donorRepo;
    private final FileRequestRepository requestRepo;
    private final FileDonationRecordRepository donationRepo;
    private final DonorMatchingService matchingService;

    public BloodDonationService(FileDonorRepository donorRepo,
                                FileRequestRepository requestRepo,
                                FileDonationRecordRepository donationRepo,
                                DonorMatchingService matchingService) {
        this.donorRepo = donorRepo;
        this.requestRepo = requestRepo;
        this.donationRepo = donationRepo;
        this.matchingService = matchingService;
    }

    // --- Objective 2: Donor Registration & Status Maintenance ---

    public Donor registerDonor(String fullName,
                               String phoneNumber,
                               String email,
                               String city,
                               String locality,
                               BloodGroup bloodGroup,
                               int age,
                               LocalDate lastDonationDate) {
        String validName = ValidationUtil.requireNonBlank(fullName, "Full name");
        String validPhone = ValidationUtil.validatePhone(phoneNumber);
        String validEmail = ValidationUtil.validateOptionalEmail(email);
        String validCity = ValidationUtil.requireNonBlank(city, "City");
        String validLocality = locality == null ? "" : locality.trim();
        ValidationUtil.validateDonorAge(age);

        if (bloodGroup == null) {
            throw new ValidationException("Blood group is required.");
        }
        if (lastDonationDate != null && lastDonationDate.isAfter(LocalDate.now())) {
            throw new ValidationException("Last donation date cannot be in the future.");
        }
        if (donorRepo.findByPhone(validPhone).isPresent()) {
            throw new DuplicateDonorException("A donor with phone number " + validPhone + " is already registered.");
        }

        String id = generateShortId("DNR");
        LocalDateTime now = LocalDateTime.now();
        DonorStatus initialStatus = (lastDonationDate != null
                && LocalDate.now().isBefore(lastDonationDate.plusDays(Donor.COOLDOWN_DAYS)))
                ? DonorStatus.RECENTLY_DONATED
                : DonorStatus.AVAILABLE;

        Donor donor = new Donor(
                id,
                validName,
                validPhone,
                validEmail,
                validCity,
                validLocality,
                bloodGroup,
                age,
                initialStatus,
                lastDonationDate,
                false,
                lastDonationDate != null ? 1 : 0,
                now,
                now
        );
        return donorRepo.save(donor);
    }

    public Donor findDonorByIdOrPhone(String idOrPhone) {
        String query = ValidationUtil.requireNonBlank(idOrPhone, "Donor ID or phone number");
        return donorRepo.findById(query.toUpperCase())
                .or(() -> donorRepo.findByPhone(query.replaceAll("[\\s-]", "")))
                .orElseThrow(() -> new EntityNotFoundException("Donor not found for identifier: " + query));
    }

    public Optional<Donor> findDonorOptional(String donorId) {
        if (donorId == null || donorId.isBlank()) {
            return Optional.empty();
        }
        return donorRepo.findById(donorId);
    }

    public Donor updateDonorStatusAndProfile(String idOrPhone,
                                             DonorStatus newStatus,
                                             String city,
                                             String locality,
                                             LocalDate newLastDonationDate) {
        Donor donor = findDonorByIdOrPhone(idOrPhone);
        LocalDate today = LocalDate.now();
        if (newLastDonationDate != null && newLastDonationDate.isAfter(today)) {
            throw new ValidationException("Donation date cannot be in the future.");
        }
        LocalDate lastDonationDate = newLastDonationDate == null ? donor.getLastDonationDate() : newLastDonationDate;
        LocalDate cooldownEnd = lastDonationDate == null ? today : lastDonationDate.plusDays(Donor.COOLDOWN_DAYS);
        DonorStatus status = newStatus == null ? donor.getStatus() : newStatus;
        if (status == DonorStatus.AVAILABLE && today.isBefore(cooldownEnd)) {
            if (newStatus == DonorStatus.AVAILABLE) {
                throw new ValidationException("Donor cannot be set to AVAILABLE until 90-day cooldown ends on " + cooldownEnd);
            }
            status = DonorStatus.RECENTLY_DONATED;
        }

        Donor updated = new Donor(donor.getId(), donor.getFullName(), donor.getPhoneNumber(), donor.getEmail(),
                city == null || city.isBlank() ? donor.getCity() : city.trim(),
                locality == null ? donor.getLocality() : locality.trim(), donor.getBloodGroup(), donor.getAge(),
                status, lastDonationDate, donor.isVerified(), donor.getTotalDonations(), donor.getCreatedAt(),
                LocalDateTime.now());
        return donorRepo.save(updated);
    }

    public Donor setDonorVerified(String donorId, boolean verified) {
        Donor donor = donorRepo.findById(donorId)
                .orElseThrow(() -> new EntityNotFoundException("Donor not found: " + donorId));
        donor.setVerified(verified);
        return donorRepo.save(donor);
    }

    public boolean deleteDonor(String donorId) {
        return donorRepo.deleteById(donorId);
    }

    public List<Donor> listAllDonors() {
        return donorRepo.findAll().stream()
                .sorted(Comparator.comparing(Donor::getCreatedAt).reversed())
                .toList();
    }

    // --- Objective 3: Location & Blood Group Search ---

    public List<Donor> searchDonors(BloodGroup bloodGroup,
                                    String locationQuery,
                                    boolean includeCompatible,
                                    boolean onlyReady) {
        return matchingService.searchAndRank(
                donorRepo.findAll(),
                bloodGroup,
                locationQuery,
                includeCompatible,
                onlyReady
        );
    }

    // --- Objective 1 & 4: Online Request Submission & Tracking ---

    public BloodRequest submitBloodRequest(String patientName,
                                           BloodGroup requiredBloodGroup,
                                           int unitsRequired,
                                           String hospitalName,
                                           String city,
                                           String locality,
                                           String contactPhone,
                                           String requesterName,
                                           UrgencyLevel urgency,
                                           String notes) {
        return submitBloodRequest(patientName, requiredBloodGroup, unitsRequired, hospitalName,
                city, locality, contactPhone, requesterName, urgency, notes, null, null);
    }

    public BloodRequest submitBloodRequest(String patientName,
                                           BloodGroup requiredBloodGroup,
                                           int unitsRequired,
                                           String hospitalName,
                                           String city,
                                           String locality,
                                           String contactPhone,
                                           String requesterName,
                                           UrgencyLevel urgency,
                                           String notes,
                                           Double latitude,
                                           Double longitude) {
        String validPatient = ValidationUtil.requireNonBlank(patientName, "Patient name");
        if (requiredBloodGroup == null) {
            throw new ValidationException("Required blood group is required.");
        }
        ValidationUtil.validateUnits(unitsRequired);
        String validHospital = ValidationUtil.requireNonBlank(hospitalName, "Hospital name");
        String validCity = ValidationUtil.requireNonBlank(city, "City");
        String validPhone = ValidationUtil.validatePhone(contactPhone);
        String validRequester = requesterName == null || requesterName.isBlank() ? validPatient : requesterName.trim();

        String id = generateShortId("REQ");
        String trackingCode = generateTrackingCode();
        LocalDateTime now = LocalDateTime.now();
        String trimmedLocality = locality == null ? "" : locality.trim();
        Double resolvedLat = latitude;
        Double resolvedLng = longitude;
        if (resolvedLat == null || resolvedLng == null) {
            LocationResolver.Coordinates resolvedCoords =
                    LocationResolver.resolveHospitalCoordinates(validHospital, validCity, trimmedLocality);
            if (resolvedCoords != null) {
                resolvedLat = resolvedCoords.latitude();
                resolvedLng = resolvedCoords.longitude();
            }
        }

        BloodRequest request = new BloodRequest(
                id,
                trackingCode,
                validPatient,
                requiredBloodGroup,
                unitsRequired,
                validHospital,
                validCity,
                trimmedLocality,
                validPhone,
                validRequester,
                urgency != null ? urgency : UrgencyLevel.NORMAL,
                RequestStatus.PENDING,
                null,
                null,
                notes == null ? "" : notes.trim(),
                now,
                now,
                List.of(),
                resolvedLat,
                resolvedLng
        );
        request.appendTimelineEvent("Request submitted online (" + request.getUrgency().name() + ") for "
                + unitsRequired + " unit(s) of " + requiredBloodGroup.getLabel() + " at " + validHospital);

        // Suggest / auto-note how many ready compatible donors exist in the city
        List<Donor> matchedCandidates = searchDonors(requiredBloodGroup, validCity, true, true);
        if (!matchedCandidates.isEmpty()) {
            request.appendTimelineEvent("System identified " + matchedCandidates.size()
                    + " ready compatible donor(s) in " + validCity + ".");
        }

        return requestRepo.save(request);
    }

    public BloodRequest trackByCode(String trackingCode) {
        String code = ValidationUtil.requireNonBlank(trackingCode, "Tracking code");
        return requestRepo.findByTrackingCode(code)
                .or(() -> requestRepo.findById(code.toUpperCase()))
                .orElseThrow(() -> new EntityNotFoundException("No blood request found for tracking code: " + code));
    }

    public List<BloodRequest> trackByPhone(String phone) {
        String validPhone = ValidationUtil.validatePhone(phone);
        return requestRepo.findByContactPhone(validPhone).stream()
                .sorted(Comparator.comparing(BloodRequest::getCreatedAt).reversed())
                .toList();
    }

    public List<BloodRequest> listAllRequests() {
        return requestRepo.findAll().stream()
                .sorted(Comparator
                        .comparingInt((BloodRequest r) -> r.getStatus().isTerminal() ? 1 : 0)
                        .thenComparing(Comparator.comparingInt((BloodRequest r) -> r.getUrgency().getPriorityWeight()).reversed())
                        .thenComparing(BloodRequest::getCreatedAt, Comparator.reverseOrder()))
                .toList();
    }

    // --- Objective 5: Administrator Workflow & Analytics Dashboard ---

    public BloodRequest assignDonorToRequest(String requestIdOrCode, String donorId) {
        BloodRequest request = resolveRequest(requestIdOrCode);
        if (request.getStatus().isTerminal()) {
            throw new ValidationException("Cannot assign a donor to a " + request.getStatus() + " request.");
        }
        Donor donor = donorRepo.findById(donorId)
                .orElseThrow(() -> new EntityNotFoundException("Donor not found: " + donorId));

        if (!donor.getBloodGroup().canDonateTo(request.getRequiredBloodGroup())) {
            throw new ValidationException("Blood group " + donor.getBloodGroup().getLabel()
                    + " is incompatible with patient blood group " + request.getRequiredBloodGroup().getLabel());
        }
        if (!donor.isReadyToDonate(LocalDate.now())) {
            throw new ValidationException("Donor " + donor.getFullName() + " is not currently available/eligible.");
        }

        request.setAssignedDonorId(donor.getId());
        request.setAssignedDonorName(donor.getFullName() + " (" + donor.getBloodGroup().getLabel() + ")");
        request.setStatus(RequestStatus.MATCHED);
        request.appendTimelineEvent("Matched with donor " + donor.getFullName() + " [" + donor.getId() + "]");
        return requestRepo.save(request);
    }

    public synchronized BloodRequest updateRequestStatus(String requestIdOrCode, RequestStatus newStatus, String adminNote) {
        BloodRequest request = resolveRequest(requestIdOrCode);
        if (request.getStatus() == newStatus) {
            return request;
        }
        if (request.getStatus().isTerminal()) {
            throw new ValidationException("Request is already " + request.getStatus() + " and cannot transition.");
        }

        request.setStatus(newStatus);
        String noteSuffix = (adminNote != null && !adminNote.isBlank()) ? " — " + adminNote.trim() : "";
        request.appendTimelineEvent("Status updated to " + newStatus.getDisplayName() + noteSuffix);

        if (newStatus == RequestStatus.FULFILLED) {
            recordFulfillment(request);
        }
        return requestRepo.save(request);
    }

    private void recordFulfillment(BloodRequest request) {
        if (request.getAssignedDonorId() == null || request.getAssignedDonorId().isBlank()) {
            return;
        }
        donorRepo.findById(request.getAssignedDonorId()).ifPresent(donor -> {
            LocalDate today = LocalDate.now();
            donor.recordCompletedDonation(today);
            donorRepo.save(donor);

            DonationRecord record = new DonationRecord(
                    generateShortId("DON"),
                    donor.getId(),
                    donor.getFullName(),
                    request.getId(),
                    request.getTrackingCode(),
                    donor.getBloodGroup(),
                    request.getUnitsRequired(),
                    request.getHospitalName(),
                    request.getCity(),
                    today
            );
            donationRepo.save(record);
            request.appendTimelineEvent("Donation recorded for " + donor.getFullName()
                    + ". Donor enters 90-day cooldown.");
        });
    }

    public List<DonationRecord> listDonationHistory() {
        return donationRepo.findAll().stream()
                .sorted(Comparator.comparing(DonationRecord::donationDate).reversed())
                .toList();
    }

    public List<DonationRecord> listDonationsForDonor(String donorId) {
        if (donorId == null || donorId.isBlank()) {
            return List.of();
        }
        return donationRepo.findAll().stream()
                .filter(rec -> rec.donorId().equalsIgnoreCase(donorId))
                .sorted(Comparator.comparing(DonationRecord::donationDate).reversed())
                .toList();
    }

    public List<BloodRequest> listCompatibleRequestsForDonor(Donor donor) {
        if (donor == null) {
            return List.of();
        }
        String donorCity = donor.getCity() == null ? "" : donor.getCity().trim().toLowerCase();
        return requestRepo.findAll().stream()
                .filter(r -> !r.getStatus().isTerminal())
                .filter(r -> donor.getBloodGroup().canDonateTo(r.getRequiredBloodGroup()))
                .sorted(Comparator
                        .comparingInt((BloodRequest r) -> {
                            String reqCity = r.getCity() == null ? "" : r.getCity().trim().toLowerCase();
                            return (!donorCity.isEmpty() && reqCity.equals(donorCity)) ? 0 : 1;
                        })
                        .thenComparing(Comparator.comparingInt((BloodRequest r) -> r.getUrgency().getPriorityWeight()).reversed())
                        .thenComparing(BloodRequest::getCreatedAt, Comparator.reverseOrder()))
                .toList();
    }

    public List<BloodRequest> listRequestsForRequester(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            return List.of();
        }
        String cleanPhone = phoneNumber.replaceAll("[\\s-]", "");
        return requestRepo.findByContactPhone(cleanPhone).stream()
                .sorted(Comparator.comparing(BloodRequest::getCreatedAt).reversed())
                .toList();
    }

    public DashboardStats getDashboardStats() {
        List<Donor> donors = donorRepo.findAll();
        List<BloodRequest> requests = requestRepo.findAll();
        List<DonationRecord> donations = donationRepo.findAll();
        LocalDate today = LocalDate.now();

        long availableCount = donors.stream().filter(d -> d.getStatus() == DonorStatus.AVAILABLE).count();
        long eligibleCount = donors.stream().filter(d -> d.isReadyToDonate(today)).count();
        long verifiedCount = donors.stream().filter(Donor::isVerified).count();

        long pendingCount = requests.stream().filter(r -> r.getStatus() == RequestStatus.PENDING).count();
        long criticalActive = requests.stream()
                .filter(r -> !r.getStatus().isTerminal() && r.getUrgency() == UrgencyLevel.CRITICAL)
                .count();
        long fulfilledCount = requests.stream().filter(r -> r.getStatus() == RequestStatus.FULFILLED).count();
        long totalUnits = donations.stream().mapToLong(DonationRecord::unitsDonated).sum();

        Map<String, Long> byGroup = new LinkedHashMap<>();
        Map<String, Long> availableByGroup = new LinkedHashMap<>();
        for (BloodGroup bg : BloodGroup.values()) {
            long totalBg = donors.stream().filter(d -> d.getBloodGroup() == bg).count();
            long availBg = donors.stream().filter(d -> d.getBloodGroup() == bg && d.isReadyToDonate(today)).count();
            byGroup.put(bg.getLabel(), totalBg);
            availableByGroup.put(bg.getLabel(), availBg);
        }

        Map<String, Long> byCity = donors.stream()
                .collect(Collectors.groupingBy(
                        d -> d.getCity() == null || d.getCity().isBlank() ? "Unknown" : d.getCity(),
                        Collectors.counting()
                ))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new
                ));

        Map<String, Long> reqByStatus = new LinkedHashMap<>();
        for (RequestStatus rs : RequestStatus.values()) {
            reqByStatus.put(rs.name(), requests.stream().filter(r -> r.getStatus() == rs).count());
        }

        return new DashboardStats(
                donors.size(),
                availableCount,
                eligibleCount,
                verifiedCount,
                requests.size(),
                pendingCount,
                criticalActive,
                fulfilledCount,
                totalUnits,
                byGroup,
                availableByGroup,
                byCity,
                reqByStatus
        );
    }

    private BloodRequest resolveRequest(String idOrCode) {
        return requestRepo.findById(idOrCode)
                .or(() -> requestRepo.findByTrackingCode(idOrCode))
                .orElseThrow(() -> new EntityNotFoundException("Blood request not found: " + idOrCode));
    }

    private String generateShortId(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private String generateTrackingCode() {
        long seq = requestRepo.count() + 1001;
        String candidate = "BDMS-" + seq;
        while (requestRepo.findByTrackingCode(candidate).isPresent()) {
            seq++;
            candidate = "BDMS-" + seq;
        }
        return candidate;
    }
}
