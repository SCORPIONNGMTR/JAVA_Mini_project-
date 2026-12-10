package com.nie.bdms.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents an online blood donation request submitted by a patient, family member, or hospital.
 * Maintains lifecycle state, matched donor metadata, and an auditable timeline of updates.
 */
public class BloodRequest {
    private final String id;
    private final String trackingCode;
    private String patientName;
    private BloodGroup requiredBloodGroup;
    private int unitsRequired;
    private String hospitalName;
    private String city;
    private String locality;
    private String contactPhone;
    private String requesterName;
    private UrgencyLevel urgency;
    private RequestStatus status;
    private String assignedDonorId;
    private String assignedDonorName;
    private String notes;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private final List<String> timeline;
    private Double latitude;
    private Double longitude;

    public BloodRequest(String id,
                        String trackingCode,
                        String patientName,
                        BloodGroup requiredBloodGroup,
                        int unitsRequired,
                        String hospitalName,
                        String city,
                        String locality,
                        String contactPhone,
                        String requesterName,
                        UrgencyLevel urgency,
                        RequestStatus status,
                        String assignedDonorId,
                        String assignedDonorName,
                        String notes,
                        LocalDateTime createdAt,
                        LocalDateTime updatedAt,
                        List<String> timeline) {
        this(id, trackingCode, patientName, requiredBloodGroup, unitsRequired, hospitalName, city, locality,
                contactPhone, requesterName, urgency, status, assignedDonorId, assignedDonorName, notes,
                createdAt, updatedAt, timeline, null, null);
    }

    public BloodRequest(String id,
                        String trackingCode,
                        String patientName,
                        BloodGroup requiredBloodGroup,
                        int unitsRequired,
                        String hospitalName,
                        String city,
                        String locality,
                        String contactPhone,
                        String requesterName,
                        UrgencyLevel urgency,
                        RequestStatus status,
                        String assignedDonorId,
                        String assignedDonorName,
                        String notes,
                        LocalDateTime createdAt,
                        LocalDateTime updatedAt,
                        List<String> timeline,
                        Double latitude,
                        Double longitude) {
        this.id = id;
        this.trackingCode = trackingCode;
        this.patientName = patientName;
        this.requiredBloodGroup = requiredBloodGroup;
        this.unitsRequired = unitsRequired;
        this.hospitalName = hospitalName;
        this.city = city;
        this.locality = locality;
        this.contactPhone = contactPhone;
        this.requesterName = requesterName;
        this.urgency = urgency != null ? urgency : UrgencyLevel.NORMAL;
        this.status = status != null ? status : RequestStatus.PENDING;
        this.assignedDonorId = assignedDonorId;
        this.assignedDonorName = assignedDonorName;
        this.notes = notes == null ? "" : notes;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
        this.updatedAt = updatedAt != null ? updatedAt : this.createdAt;
        this.timeline = timeline != null ? new ArrayList<>(timeline) : new ArrayList<>();
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public void appendTimelineEvent(String eventDescription) {
        String timestamp = LocalDateTime.now().withNano(0).toString();
        this.timeline.add(timestamp + " :: " + eventDescription);
        this.updatedAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getTrackingCode() {
        return trackingCode;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
        this.updatedAt = LocalDateTime.now();
    }

    public BloodGroup getRequiredBloodGroup() {
        return requiredBloodGroup;
    }

    public void setRequiredBloodGroup(BloodGroup requiredBloodGroup) {
        this.requiredBloodGroup = requiredBloodGroup;
        this.updatedAt = LocalDateTime.now();
    }

    public int getUnitsRequired() {
        return unitsRequired;
    }

    public void setUnitsRequired(int unitsRequired) {
        this.unitsRequired = unitsRequired;
        this.updatedAt = LocalDateTime.now();
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public void setHospitalName(String hospitalName) {
        this.hospitalName = hospitalName;
        this.updatedAt = LocalDateTime.now();
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
        this.updatedAt = LocalDateTime.now();
    }

    public String getLocality() {
        return locality;
    }

    public void setLocality(String locality) {
        this.locality = locality;
        this.updatedAt = LocalDateTime.now();
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
        this.updatedAt = LocalDateTime.now();
    }

    public String getRequesterName() {
        return requesterName;
    }

    public void setRequesterName(String requesterName) {
        this.requesterName = requesterName;
        this.updatedAt = LocalDateTime.now();
    }

    public UrgencyLevel getUrgency() {
        return urgency;
    }

    public void setUrgency(UrgencyLevel urgency) {
        this.urgency = urgency;
        this.updatedAt = LocalDateTime.now();
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
    }

    public String getAssignedDonorId() {
        return assignedDonorId;
    }

    public void setAssignedDonorId(String assignedDonorId) {
        this.assignedDonorId = assignedDonorId;
        this.updatedAt = LocalDateTime.now();
    }

    public String getAssignedDonorName() {
        return assignedDonorName;
    }

    public void setAssignedDonorName(String assignedDonorName) {
        this.assignedDonorName = assignedDonorName;
        this.updatedAt = LocalDateTime.now();
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<String> getTimeline() {
        return Collections.unmodifiableList(timeline);
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
        this.updatedAt = LocalDateTime.now();
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
        this.updatedAt = LocalDateTime.now();
    }
}
