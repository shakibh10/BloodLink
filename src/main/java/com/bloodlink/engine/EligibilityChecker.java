package com.bloodlink.engine;

import com.bloodlink.dao.DonorDAO;
import com.bloodlink.daoimpl.DonorDAOImpl;
import com.bloodlink.model.Donor;
import com.bloodlink.util.ConfigManager;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Centralized eligibility engine responsible for evaluating and managing
 * donor availability based on the configurable donation interval rule.
 * Provides batch scanning capabilities to auto-update donor profiles.
 */
public class EligibilityChecker {
    private final DonorDAO donorDAO;

    /**
     * Default constructor using concrete JDBC DAO.
     */
    public EligibilityChecker() {
        this.donorDAO = new DonorDAOImpl();
    }

    /**
     * Injectable constructor for testing.
     */
    public EligibilityChecker(DonorDAO donorDAO) {
        this.donorDAO = donorDAO;
    }

    /**
     * Checks if a specific donor is eligible to donate blood.
     * A donor is eligible if they have never donated or if at least 90 days
     * have elapsed since their last donation.
     * 
     * @param donor the Donor to evaluate
     * @return true if the donor is eligible, false otherwise
     */
    public boolean isEligible(Donor donor) {
        if (donor == null) {
            return false;
        }
        if (donor.getLastDonationDate() == null) {
            return true; // Never donated; eligible by default
        }

        long daysSinceLastDonation = ChronoUnit.DAYS.between(donor.getLastDonationDate(), LocalDate.now());
        return daysSinceLastDonation >= ConfigManager.getDonationIntervalDays();
    }

    /**
     * Calculates the number of days remaining until a donor becomes eligible.
     * Returns 0 if the donor is already eligible.
     * 
     * @param donor the Donor to evaluate
     * @return the number of days remaining (0 if already eligible)
     */
    public long getDaysUntilEligible(Donor donor) {
        if (donor == null || donor.getLastDonationDate() == null) {
            return 0; // Already eligible
        }

        long daysSince = ChronoUnit.DAYS.between(donor.getLastDonationDate(), LocalDate.now());
        long remaining = ConfigManager.getDonationIntervalDays() - daysSince;
        return Math.max(0, remaining);
    }

    /**
     * Returns a human-readable eligibility status string for a donor.
     * 
     * @param donor the Donor to evaluate
     * @return descriptive status message
     */
    public String getEligibilityStatus(Donor donor) {
        if (donor == null) {
            return "Unknown donor.";
        }
        if (donor.getLastDonationDate() == null) {
            return "Eligible (No previous donations recorded).";
        }

        long daysSince = ChronoUnit.DAYS.between(donor.getLastDonationDate(), LocalDate.now());
        int minInterval = ConfigManager.getDonationIntervalDays();
        if (daysSince >= minInterval) {
            return "Eligible (" + daysSince + " days since last donation on " + donor.getLastDonationDate() + ").";
        } else {
            long daysRemaining = minInterval - daysSince;
            return "Ineligible (" + daysRemaining + " days remaining until eligible. Last donation: " + donor.getLastDonationDate() + ").";
        }
    }

    /**
     * Scans all donors and auto-updates their availability status based on
     * current eligibility calculations. This corrects any stale availability
     * flags in the database.
     * 
     * For example, a donor marked unavailable 90+ days ago should be
     * automatically restored to available status.
     * 
     * @return the number of donor profiles that were updated
     */
    public int scanAndUpdateEligibility() {
        List<Donor> allDonors = donorDAO.findAll();
        int updatedCount = 0;

        for (Donor donor : allDonors) {
            boolean shouldBeEligible = isEligible(donor);
            boolean currentStatus = donor.isAvailabilityStatus();

            // Only update if the status has changed
            if (shouldBeEligible != currentStatus) {
                donor.setAvailabilityStatus(shouldBeEligible);
                donorDAO.update(donor);
                updatedCount++;

                System.out.println("[EligibilityChecker] Updated donor ID: " + donor.getId() +
                        " (" + donor.getFullName() + ") availability to: " + shouldBeEligible);
            }
        }

        System.out.println("[EligibilityChecker] Scan complete. Total profiles updated: " + updatedCount);
        return updatedCount;
    }

    /**
     * Returns the minimum donation interval constant.
     * 
     * @return the minimum days between donations
     */
    public int getMinimumIntervalDays() {
        return ConfigManager.getDonationIntervalDays();
    }
}
