package com.nie.bdms.model;

import com.nie.bdms.exception.ValidationException;

/**
 * Application user roles for portal authentication and authorization.
 */
public enum UserRole {
    DONOR("Blood Donor"),
    REQUESTER("Blood Requester / Patient"),
    HOSPITAL_STAFF("Hospital / Blood Bank Staff"),
    ADMIN("Administrator");

    private final String displayName;

    UserRole(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static UserRole fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("User role is required.");
        }
        String normalized = raw.trim().toUpperCase().replace('-', '_').replace(' ', '_');
        return switch (normalized) {
            case "DONOR", "BLOOD_DONOR" -> DONOR;
            case "REQUESTER", "PATIENT", "BLOOD_REQUESTER" -> REQUESTER;
            case "HOSPITAL_STAFF", "HOSPITAL", "STAFF", "BLOOD_BANK" -> HOSPITAL_STAFF;
            case "ADMIN", "ADMINISTRATOR" -> ADMIN;
            default -> throw new ValidationException("Invalid user role: " + raw);
        };
    }
}
