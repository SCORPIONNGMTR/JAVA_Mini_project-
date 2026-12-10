package com.nie.bdms.model;

import java.time.LocalDate;

/**
 * Immutable audit record for a completed blood donation.
 */
public record DonationRecord(
        String id,
        String donorId,
        String donorName,
        String requestId,
        String trackingCode,
        BloodGroup bloodGroup,
        int unitsDonated,
        String hospitalName,
        String city,
        LocalDate donationDate
) {
}
