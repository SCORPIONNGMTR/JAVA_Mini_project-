package com.nie.bdms.model;

import com.nie.bdms.exception.ValidationException;

/**
 * Urgency classification for patient blood requests, ordered by priority weight.
 */
public enum UrgencyLevel {
    CRITICAL(3, "Critical (Immediate / ICU)"),
    HIGH(2, "High (Within 24 Hours)"),
    NORMAL(1, "Normal (Scheduled)");

    private final int priorityWeight;
    private final String description;

    UrgencyLevel(int priorityWeight, String description) {
        this.priorityWeight = priorityWeight;
        this.description = description;
    }

    public int getPriorityWeight() {
        return priorityWeight;
    }

    public String getDescription() {
        return description;
    }

    public static UrgencyLevel fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return NORMAL;
        }
        String normalized = raw.trim().toUpperCase();
        for (UrgencyLevel level : values()) {
            if (level.name().equalsIgnoreCase(normalized)) {
                return level;
            }
        }
        throw new ValidationException("Invalid urgency level: " + raw + ". Expected CRITICAL, HIGH, or NORMAL.");
    }
}
