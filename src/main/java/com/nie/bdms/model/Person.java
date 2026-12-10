package com.nie.bdms.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Abstract base class representing a person in the Blood Donation Management System.
 * Demonstrates OOP abstraction and encapsulation of shared identity, contact, and location fields.
 */
public abstract class Person {
    private final String id;
    private String fullName;
    private String phoneNumber;
    private String email;
    private String city;
    private String locality;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    protected Person(String id,
                     String fullName,
                     String phoneNumber,
                     String email,
                     String city,
                     String locality,
                     LocalDateTime createdAt,
                     LocalDateTime updatedAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.fullName = fullName;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.city = city;
        this.locality = locality;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
        this.updatedAt = updatedAt != null ? updatedAt : this.createdAt;
    }

    public abstract String getRoleLabel();

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
        touch();
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        touch();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        touch();
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
        touch();
    }

    public String getLocality() {
        return locality;
    }

    public void setLocality(String locality) {
        this.locality = locality;
        touch();
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    protected void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public String getFormattedLocation() {
        if (locality == null || locality.isBlank()) {
            return city;
        }
        return locality + ", " + city;
    }
}
