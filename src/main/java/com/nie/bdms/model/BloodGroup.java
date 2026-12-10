package com.nie.bdms.model;

import com.nie.bdms.exception.ValidationException;

import java.util.Arrays;
import java.util.List;

/**
 * Represents standard ABO/Rh blood groups along with medical RBC compatibility rules.
 */
public enum BloodGroup {
    O_NEG("O-"),
    O_POS("O+"),
    A_NEG("A-"),
    A_POS("A+"),
    B_NEG("B-"),
    B_POS("B+"),
    AB_NEG("AB-"),
    AB_POS("AB+");

    private final String label;

    BloodGroup(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Checks whether a donor with this blood group can safely donate red blood cells
     * to a patient with the given recipient blood group.
     */
    public boolean canDonateTo(BloodGroup recipient) {
        if (recipient == null) {
            return false;
        }
        return switch (this) {
            case O_NEG -> true; // Universal RBC donor
            case O_POS -> recipient == O_POS || recipient == A_POS || recipient == B_POS || recipient == AB_POS;
            case A_NEG -> recipient == A_NEG || recipient == A_POS || recipient == AB_NEG || recipient == AB_POS;
            case A_POS -> recipient == A_POS || recipient == AB_POS;
            case B_NEG -> recipient == B_NEG || recipient == B_POS || recipient == AB_NEG || recipient == AB_POS;
            case B_POS -> recipient == B_POS || recipient == AB_POS;
            case AB_NEG -> recipient == AB_NEG || recipient == AB_POS;
            case AB_POS -> recipient == AB_POS; // Universal RBC recipient
        };
    }

    /**
     * Returns all blood groups that can donate to the specified recipient blood group.
     */
    public static List<BloodGroup> compatibleDonorGroupsFor(BloodGroup recipient) {
        return Arrays.stream(values())
                .filter(donorGroup -> donorGroup.canDonateTo(recipient))
                .toList();
    }

    /**
     * Parses labels like "A+", "O-", "AB+", or enum names like "A_POS".
     */
    public static BloodGroup fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Blood group is required.");
        }
        String normalized = raw.trim().toUpperCase();
        for (BloodGroup bg : values()) {
            if (bg.label.equalsIgnoreCase(normalized) || bg.name().equalsIgnoreCase(normalized)) {
                return bg;
            }
        }
        throw new ValidationException("Unsupported blood group: " + raw + ". Valid values: O-, O+, A-, A+, B-, B+, AB-, AB+");
    }

    @Override
    public String toString() {
        return label;
    }
}
