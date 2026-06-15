package com.bloodlink.service;

import com.bloodlink.dao.*;
import com.bloodlink.daoimpl.*;
import com.bloodlink.model.ActivityLog;
import com.bloodlink.model.BloodRequest;
import com.bloodlink.model.Donation;
import com.bloodlink.model.Donor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service class coordinating statistics aggregation for the Dashboard interface.
 * Connects multiple standard DAOs to provide metrics for charts and lists.
 */
public class DashboardService {

    private final DonorDAO donorDAO;
    private final BloodRequestDAO requestDAO;
    private final DonationDAO donationDAO;
    private final ActivityLogDAO activityLogDAO;

    /**
     * Default constructor initializing concrete JDBC DAOs.
     */
    public DashboardService() {
        this.donorDAO = new DonorDAOImpl();
        this.requestDAO = new BloodRequestDAOImpl();
        this.donationDAO = new DonationDAOImpl();
        this.activityLogDAO = new ActivityLogDAOImpl();
    }

    /**
     * Injectable constructor for testing.
     */
    public DashboardService(DonorDAO donorDAO, BloodRequestDAO requestDAO, 
                            DonationDAO donationDAO, ActivityLogDAO activityLogDAO) {
        this.donorDAO = donorDAO;
        this.requestDAO = requestDAO;
        this.donationDAO = donationDAO;
        this.activityLogDAO = activityLogDAO;
    }

    /**
     * Aggregates and returns core system counts and volumes.
     * 
     * Key metrics returned:
     * - totalDonors
     * - availableDonors
     * - totalRequests
     * - pendingRequests
     * - totalDonations
     * - totalVolumeMl
     *
     * @return Map of count keys to integer values
     */
    public Map<String, Integer> getCoreSummaryMetrics() {
        Map<String, Integer> metrics = new HashMap<>();

        List<Donor> donors = donorDAO.findAll();
        List<BloodRequest> requests = requestDAO.findAll();
        List<Donation> donations = donationDAO.findAll();

        metrics.put("totalDonors", donors.size());
        metrics.put("availableDonors", (int) donors.stream().filter(Donor::isAvailabilityStatus).count());
        metrics.put("totalRequests", requests.size());
        metrics.put("pendingRequests", (int) requests.stream().filter(r -> r.getStatus() == BloodRequest.RequestStatus.PENDING).count());
        metrics.put("totalDonations", donations.size());

        // Sum volume for approved donations
        int totalVolume = donations.stream()
                .filter(d -> d.getStatus() == Donation.DonationStatus.APPROVED)
                .mapToInt(Donation::getVolumeMl)
                .sum();
        metrics.put("totalVolumeMl", totalVolume);

        return metrics;
    }

    /**
     * Computes the distribution of donors across the 8 standard blood groups.
     *
     * @return Map of blood group names to donor counts
     */
    public Map<String, Integer> getDonorCountByBloodGroup() {
        List<Donor> donors = donorDAO.findAll();
        
        // Group and count using Stream collectors
        Map<String, Long> grouped = donors.stream()
                .collect(Collectors.groupingBy(Donor::getBloodGroup, Collectors.counting()));

        // Convert Long counts to Integer for chart compatibility
        Map<String, Integer> distribution = new HashMap<>();
        for (Map.Entry<String, Long> entry : grouped.entrySet()) {
            distribution.put(entry.getKey(), entry.getValue().intValue());
        }

        // Initialize standard groups with 0 if missing
        String[] standardGroups = {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};
        for (String bg : standardGroups) {
            distribution.putIfAbsent(bg, 0);
        }

        return distribution;
    }

    /**
     * Computes the distribution of blood requests by their lifecycle status.
     *
     * @return Map of request status names to counts
     */
    public Map<String, Integer> getRequestCountByStatus() {
        List<BloodRequest> requests = requestDAO.findAll();

        Map<String, Long> grouped = requests.stream()
                .collect(Collectors.groupingBy(r -> r.getStatus().name(), Collectors.counting()));

        Map<String, Integer> distribution = new HashMap<>();
        for (Map.Entry<String, Long> entry : grouped.entrySet()) {
            distribution.put(entry.getKey(), entry.getValue().intValue());
        }

        // Ensure all enum states exist in map
        for (BloodRequest.RequestStatus status : BloodRequest.RequestStatus.values()) {
            distribution.putIfAbsent(status.name(), 0);
        }

        return distribution;
    }

    /**
     * Fetches the recent system activity logs.
     *
     * @param limit maximum logs to return
     * @return list of recent ActivityLogs
     */
    public List<ActivityLog> getRecentActivities(int limit) {
        List<ActivityLog> allLogs = activityLogDAO.findAll();
        return allLogs.stream()
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Fetches recent donation logs.
     *
     * @param limit maximum donation records to return
     * @return list of recent Donations
     */
    public List<Donation> getRecentDonations(int limit) {
        return donationDAO.findRecentDonations(limit);
    }
}
