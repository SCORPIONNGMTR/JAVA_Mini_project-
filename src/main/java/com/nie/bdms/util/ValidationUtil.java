package com.nie.bdms.util;

import com.nie.bdms.exception.ValidationException;
import com.nie.bdms.model.Donor;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * Centralized input validation rules for the Blood Donation Management System.
 */
public final class ValidationUtil {
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[6-9]\\d{9}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private ValidationUtil() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String validatePhone(String phone) {
        String cleaned = requireNonBlank(phone, "Phone number").replaceAll("[\\s-]", "");
        if (cleaned.startsWith("+91") && cleaned.length() == 13) {
            cleaned = cleaned.substring(3);
        }
        if (!PHONE_PATTERN.matcher(cleaned).matches()) {
            throw new ValidationException("Phone number must be a valid 10-digit Indian mobile number.");
        }
        return cleaned;
    }

    public static String validateOptionalEmail(String email) {
        if (email == null || email.isBlank()) {
            return "";
        }
        String trimmed = email.trim();
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Invalid email format: " + trimmed);
        }
        return trimmed;
    }

    public static int validateDonorAge(int age) {
        if (age < Donor.MIN_DONOR_AGE || age > Donor.MAX_DONOR_AGE) {
            throw new ValidationException(
                    "Donor age must be between " + Donor.MIN_DONOR_AGE + " and " + Donor.MAX_DONOR_AGE + " years."
            );
        }
        return age;
    }

    public static int validateUnits(int units) {
        if (units < 1 || units > 10) {
            throw new ValidationException("Units required must be between 1 and 10.");
        }
        return units;
    }

    public static LocalDate parseOptionalDate(String rawDate, String fieldName) {
        if (rawDate == null || rawDate.isBlank()) {
            return null;
        }
        try {
            LocalDate parsed = LocalDate.parse(rawDate.trim());
            if (parsed.isAfter(LocalDate.now())) {
                throw new ValidationException(fieldName + " cannot be in the future.");
            }
            return parsed;
        } catch (DateTimeParseException ex) {
            throw new ValidationException("Invalid date for " + fieldName + ". Expected YYYY-MM-DD.");
        }
    }
}
