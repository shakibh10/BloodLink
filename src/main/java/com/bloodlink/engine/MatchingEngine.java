package com.bloodlink.engine;

import com.bloodlink.dao.DonorDAO;
import com.bloodlink.daoimpl.DonorDAOImpl;
import com.bloodlink.model.BloodRequest;
import com.bloodlink.model.Donor;
import com.bloodlink.util.ConfigManager;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Smart matching engine that ranks eligible donors against emergency blood requests.
 * Uses a multi-criteria scoring algorithm based on blood compatibility,
 * location proximity, availability, and recent donation activity.
 */
public class MatchingEngine {

    private final DonorDAO donorDAO;

    /**
     * Blood Compatibility Matrix.
     * Key = Recipient blood group, Value = Set of compatible donor blood groups.
     * Based on standard medical transfusion compatibility rules.
     */
    private static final Map<String, Set<String>> COMPATIBILITY_MAP = new HashMap<>();

    static {
        COMPATIBILITY_MAP.put("O-",  Set.of("O-"));
        COMPATIBILITY_MAP.put("O+",  Set.of("O-", "O+"));
        COMPATIBILITY_MAP.put("A-",  Set.of("O-", "A-"));
        COMPATIBILITY_MAP.put("A+",  Set.of("O-", "O+", "A-", "A+"));
        COMPATIBILITY_MAP.put("B-",  Set.of("O-", "B-"));
        COMPATIBILITY_MAP.put("B+",  Set.of("O-", "O+", "B-", "B+"));
        COMPATIBILITY_MAP.put("AB-", Set.of("O-", "A-", "B-", "AB-"));
        COMPATIBILITY_MAP.put("AB+", Set.of("O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+"));
    }

    /**
     * Default constructor using concrete JDBC DAO.
     */
    public MatchingEngine() {
        this.donorDAO = new DonorDAOImpl();
    }

    /**
     * Injectable constructor for testing.
     */
    public MatchingEngine(DonorDAO donorDAO) {
        this.donorDAO = donorDAO;
    }

    /**
     * Finds and ranks eligible donors for a given blood request.
     * 
     * @param request the BloodRequest specifying blood group and location
     * @return a sorted list of matching Donors (best matches first)
     */
    public List<Donor> findMatchingDonors(BloodRequest request) {
        if (request == null || request.getBloodGroup() == null) {
            return Collections.emptyList();
        }

        // 1. Get all registered donors
        List<Donor> allDonors = donorDAO.findAll();

        // 2. Get compatible blood groups for the requested type
        Set<String> compatibleGroups = COMPATIBILITY_MAP.getOrDefault(request.getBloodGroup(), Set.of(request.getBloodGroup()));

        // 3. Filter and score each donor
        List<ScoredDonor> scoredDonors = allDonors.stream()
                .filter(donor -> compatibleGroups.contains(donor.getBloodGroup())) // Blood compatibility filter
                .filter(Donor::isAvailabilityStatus)                               // Availability filter
                .map(donor -> new ScoredDonor(donor, calculateScore(donor, request)))
                .sorted(Comparator.comparingInt(ScoredDonor::score).reversed())    // Sort by descending score
                .collect(Collectors.toList());

        System.out.println("[MatchingEngine] Found " + scoredDonors.size() + " compatible donors for request ID: " + request.getId());

        // 4. Extract donor list from scored wrappers
        return scoredDonors.stream()
                .map(ScoredDonor::donor)
                .collect(Collectors.toList());
    }

    /**
     * Calculates a composite matching score for a donor against a request.
     * Higher score = better match.
     * 
     * Scoring Criteria:
     * - Exact blood group match: +30 points
     * - Compatible (but not exact) match: +15 points
     * - Same location: +25 points
     * - Recency bonus (days since last donation): up to +20 points
     * - Never donated before: +20 points
     * 
     * @param donor the Donor to evaluate
     * @param request the BloodRequest to match against
     * @return the computed score
     */
    private int calculateScore(Donor donor, BloodRequest request) {
        int score = 0;

        // Exact blood group match bonus
        if (donor.getBloodGroup().equalsIgnoreCase(request.getBloodGroup())) {
            score += 30;
        } else {
            score += 15; // Compatible but not exact
        }

        // Location proximity bonus (case-insensitive match)
        if (donor.getLocation() != null && request.getLocation() != null &&
                donor.getLocation().equalsIgnoreCase(request.getLocation())) {
            score += 25;
        }

        // Recency bonus: Donors who donated longer ago are better candidates
        if (donor.getLastDonationDate() == null) {
            score += 20; // Never donated, fully eligible and fresh
        } else {
            long daysSince = ChronoUnit.DAYS.between(donor.getLastDonationDate(), LocalDate.now());
            if (daysSince >= 180) {
                score += 20; // Very fresh (6+ months ago)
            } else if (daysSince >= 120) {
                score += 15; // Fresh (4+ months ago)
            } else if (daysSince >= ConfigManager.getDonationIntervalDays()) {
                score += 10; // Recently eligible
            }
            // Under configured interval would have been filtered out by availability check
        }

        return score;
    }

    /**
     * Checks if a given blood group can donate to the requested blood group.
     * 
     * @param donorGroup the donor's blood group
     * @param recipientGroup the recipient's needed blood group
     * @return true if compatible
     */
    public boolean isCompatible(String donorGroup, String recipientGroup) {
        Set<String> compatible = COMPATIBILITY_MAP.get(recipientGroup);
        return compatible != null && compatible.contains(donorGroup);
    }

    /**
     * Internal record to pair a Donor with their computed score for sorting.
     */
    private record ScoredDonor(Donor donor, int score) {}
}
