package com.nie.bdms.model;

import com.nie.bdms.exception.ValidationException;

/**
 * Lifecycle states of an online blood request.
 */
public enum RequestStatus {
    PENDING("Pending Review"),
    MATCHED("Donor Matched"),
    APPROVED("Approved"),
    IN_TRANSIT("In Transit / Dispatched"),
    FULFILLED("Fulfilled"),
    CANCELLED("Cancelled");

    private final String displayName;

    RequestStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isTerminal() {
        return this == FULFILLED || this == CANCELLED;
    }

    public static RequestStatus fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Request status is required.");
        }
        String normalized = raw.trim().toUpperCase().replace(' ', '_');
        if ("DISPATCHED".equals(normalized)
                || "IN_TRANSIT".equals(normalized)
                || "IN_TRANSIT_/_DISPATCHED".equals(normalized)
                || "TRANSIT".equals(normalized)) {
            return IN_TRANSIT;
        }
        for (RequestStatus status : values()) {
            if (status.name().equalsIgnoreCase(normalized) || status.displayName.equalsIgnoreCase(raw.trim())) {
                return status;
            }
        }
        throw new ValidationException("Invalid request status: " + raw);
    }
}
