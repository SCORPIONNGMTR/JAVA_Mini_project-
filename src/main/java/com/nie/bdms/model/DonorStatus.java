package com.nie.bdms.model;

import com.nie.bdms.exception.ValidationException;

/**
 * Represents the availability state of a registered blood donor.
 */
public enum DonorStatus {
    AVAILABLE("Available"),
    UNAVAILABLE("Unavailable"),
    RECENTLY_DONATED("Recently Donated");

    private final String displayName;

    DonorStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static DonorStatus fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Donor status is required.");
        }
        String normalized = raw.trim().toUpperCase().replace(' ', '_');
        for (DonorStatus status : values()) {
            if (status.name().equalsIgnoreCase(normalized) || status.displayName.equalsIgnoreCase(raw.trim())) {
                return status;
            }
        }
        throw new ValidationException("Invalid donor status: " + raw);
    }
}
