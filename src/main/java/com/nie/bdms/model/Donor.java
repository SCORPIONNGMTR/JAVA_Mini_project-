package com.nie.bdms.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents a registered blood donor extending {@link Person}.
 * Encapsulates blood group, age, availability status, verification, and 90-day donation cooldown rules.
 */
public class Donor extends Person {
    public static final int MIN_DONOR_AGE = 18;
    public static final int MAX_DONOR_AGE = 65;
    public static final int COOLDOWN_DAYS = 90;

    private BloodGroup bloodGroup;
    private int age;
    private DonorStatus status;
    private LocalDate lastDonationDate;
    private boolean verified;
    private int totalDonations;

    public Donor(String id,
                 String fullName,
                 String phoneNumber,
                 String email,
                 String city,
                 String locality,
                 BloodGroup bloodGroup,
                 int age,
                 DonorStatus status,
                 LocalDate lastDonationDate,
                 boolean verified,
                 int totalDonations,
                 LocalDateTime createdAt,
                 LocalDateTime updatedAt) {
        super(id, fullName, phoneNumber, email, city, locality, createdAt, updatedAt);
        this.bloodGroup = bloodGroup;
        this.age = age;
        this.status = status != null ? status : DonorStatus.AVAILABLE;
        this.lastDonationDate = lastDonationDate;
        this.verified = verified;
        this.totalDonations = Math.max(0, totalDonations);
    }

    @Override
    public String getRoleLabel() {
        return "DONOR";
    }

    /**
     * Checks whether the donor satisfies age limits and the 90-day post-donation cooldown period.
     */
    public boolean isMedicallyEligible(LocalDate asOfDate) {
        if (age < MIN_DONOR_AGE || age > MAX_DONOR_AGE) {
            return false;
        }
        if (lastDonationDate == null) {
            return true;
        }
        return !asOfDate.isBefore(lastDonationDate.plusDays(COOLDOWN_DAYS));
    }

    /**
     * Returns true when the donor is marked AVAILABLE and passes medical cooldown rules.
     */
    public boolean isReadyToDonate(LocalDate asOfDate) {
        return status == DonorStatus.AVAILABLE && isMedicallyEligible(asOfDate);
    }

    public LocalDate getNextEligibleDate() {
        if (lastDonationDate == null) {
            return LocalDate.now();
        }
        LocalDate next = lastDonationDate.plusDays(COOLDOWN_DAYS);
        return next.isBefore(LocalDate.now()) ? LocalDate.now() : next;
    }

    public void recordCompletedDonation(LocalDate donationDate) {
        this.lastDonationDate = donationDate;
        this.totalDonations += 1;
        this.status = DonorStatus.RECENTLY_DONATED;
        touch();
    }

    public BloodGroup getBloodGroup() {
        return bloodGroup;
    }

    public void setBloodGroup(BloodGroup bloodGroup) {
        this.bloodGroup = bloodGroup;
        touch();
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
        touch();
    }

    public DonorStatus getStatus() {
        return status;
    }

    public void setStatus(DonorStatus status) {
        this.status = status;
        touch();
    }

    public LocalDate getLastDonationDate() {
        return lastDonationDate;
    }

    public void setLastDonationDate(LocalDate lastDonationDate) {
        this.lastDonationDate = lastDonationDate;
        touch();
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
        touch();
    }

    public int getTotalDonations() {
        return totalDonations;
    }

    public void setTotalDonations(int totalDonations) {
        this.totalDonations = Math.max(0, totalDonations);
        touch();
    }
}
