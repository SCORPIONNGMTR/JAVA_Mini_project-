package com.nie.bdms.model;

import java.util.Map;

/**
 * Aggregated analytics snapshot displayed on the Administrator Dashboard.
 */
public record DashboardStats(
        long totalDonors,
        long availableDonors,
        long eligibleDonors,
        long verifiedDonors,
        long totalRequests,
        long pendingRequests,
        long activeCriticalRequests,
        long fulfilledRequests,
        long totalUnitsDonated,
        Map<String, Long> donorsByBloodGroup,
        Map<String, Long> availableDonorsByBloodGroup,
        Map<String, Long> donorsByCity,
        Map<String, Long> requestsByStatus
) {
}
