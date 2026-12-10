package com.nie.bdms.service;

import com.nie.bdms.model.BloodGroup;
import com.nie.bdms.model.Donor;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Ranks and filters donors by medical blood compatibility, location proximity,
 * verification status, and 90-day donation cooldown eligibility.
 */
public class DonorMatchingService {

    public List<Donor> searchAndRank(List<Donor> allDonors,
                                     BloodGroup requestedGroup,
                                     String locationQuery,
                                     boolean includeCompatible,
                                     boolean onlyReadyToDonate) {
        LocalDate today = LocalDate.now();
        String normalizedLoc = locationQuery == null ? "" : locationQuery.trim().toLowerCase(Locale.ROOT);

        return allDonors.stream()
                .filter(d -> matchesBloodGroup(d, requestedGroup, includeCompatible))
                .filter(d -> matchesLocation(d, normalizedLoc))
                .filter(d -> !onlyReadyToDonate || d.isReadyToDonate(today))
                .sorted(Comparator
                        .comparingInt((Donor d) -> computeMatchScore(d, requestedGroup, normalizedLoc, today))
                        .reversed()
                        .thenComparing(Donor::getFullName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private boolean matchesBloodGroup(Donor donor, BloodGroup requestedGroup, boolean includeCompatible) {
        if (requestedGroup == null) {
            return true;
        }
        if (includeCompatible) {
            return donor.getBloodGroup().canDonateTo(requestedGroup);
        }
        return donor.getBloodGroup() == requestedGroup;
    }

    private boolean matchesLocation(Donor donor, String normalizedLoc) {
        if (normalizedLoc.isEmpty()) {
            return true;
        }
        String city = donor.getCity() == null ? "" : donor.getCity().toLowerCase(Locale.ROOT);
        String locality = donor.getLocality() == null ? "" : donor.getLocality().toLowerCase(Locale.ROOT);
        String location = donor.getFormattedLocation().toLowerCase(Locale.ROOT);
        return city.contains(normalizedLoc) || locality.contains(normalizedLoc) || location.contains(normalizedLoc);
    }

    /**
     * Computes a deterministic priority score for donor-patient matching:
     * +100 if medically ready (AVAILABLE & 90-day cooldown satisfied)
     * +50  for exact blood group match (vs compatible alternative)
     * +30  for exact/partial locality match, +20 for city match
     * +15  if admin-verified
     */
    public int computeMatchScore(Donor donor, BloodGroup requestedGroup, String normalizedLoc, LocalDate today) {
        int score = 0;
        if (donor.isReadyToDonate(today)) {
            score += 100;
        } else if (donor.isMedicallyEligible(today)) {
            score += 25;
        }
        if (requestedGroup != null) {
            if (donor.getBloodGroup() == requestedGroup) {
                score += 50;
            } else if (donor.getBloodGroup().canDonateTo(requestedGroup)) {
                score += 20;
            }
        }
        if (!normalizedLoc.isEmpty()) {
            String city = donor.getCity() == null ? "" : donor.getCity().toLowerCase(Locale.ROOT);
            String locality = donor.getLocality() == null ? "" : donor.getLocality().toLowerCase(Locale.ROOT);
            if (locality.equals(normalizedLoc) || city.equals(normalizedLoc)) {
                score += 35;
            } else if (locality.contains(normalizedLoc)) {
                score += 25;
            } else if (city.contains(normalizedLoc)) {
                score += 20;
            }
        }
        if (donor.isVerified()) {
            score += 15;
        }
        return score;
    }
}
