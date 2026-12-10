package com.nie.bdms.model;

import java.time.LocalDateTime;

/**
 * Represents a persisted user account for role-based portal login.
 */
public class UserAccount {
    private final String id;
    private final UserRole role;
    private final String username;
    private final String fullName;
    private final String phoneNumber;
    private String passwordHash;
    private String linkedDonorId;
    private String hospitalName;
    private String city;
    private final LocalDateTime createdAt;

    public UserAccount(String id,
                       UserRole role,
                       String username,
                       String fullName,
                       String phoneNumber,
                       String passwordHash,
                       String linkedDonorId,
                       String hospitalName,
                       String city,
                       LocalDateTime createdAt) {
        this.id = id;
        this.role = role;
        this.username = username;
        this.fullName = fullName;
        this.phoneNumber = phoneNumber == null ? "" : phoneNumber;
        this.passwordHash = passwordHash;
        this.linkedDonorId = linkedDonorId == null ? "" : linkedDonorId;
        this.hospitalName = hospitalName == null ? "" : hospitalName;
        this.city = city == null ? "" : city;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public UserRole getRole() {
        return role;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getLinkedDonorId() {
        return linkedDonorId;
    }

    public void setLinkedDonorId(String linkedDonorId) {
        this.linkedDonorId = linkedDonorId == null ? "" : linkedDonorId;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public void setHospitalName(String hospitalName) {
        this.hospitalName = hospitalName == null ? "" : hospitalName;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city == null ? "" : city;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
