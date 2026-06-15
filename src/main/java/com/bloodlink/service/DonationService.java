package com.bloodlink.service;

import com.bloodlink.dao.DonationDAO;
import com.bloodlink.dao.DonorDAO;
import com.bloodlink.daoimpl.DonationDAOImpl;
import com.bloodlink.daoimpl.DonorDAOImpl;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.Donation;
import com.bloodlink.model.Donor;
import com.bloodlink.util.ConfigManager;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Service class implementing business rules for logging and managing donations,
 * including donor eligibility checks and cascade profile updates.
 */
public class DonationService {

    private final DonationDAO donationDAO;
    private final DonorDAO donorDAO;

    /**
     * Default constructor initializing concrete JDBC DAO implementations.
     */
    public DonationService() {
        this.donationDAO = new DonationDAOImpl();
        this.donorDAO = new DonorDAOImpl();
    }

    /**
     * Constructor allowing injection of custom/mock DAO implementations (for unit testing).
     * 
     * @param donationDAO concrete/mock Donation DAO
     * @param donorDAO concrete/mock Donor DAO
     */
    public DonationService(DonationDAO donationDAO, DonorDAO donorDAO) {
        this.donationDAO = donationDAO;
        this.donorDAO = donorDAO;
    }

    /**
     * Records a new blood donation event and updates the donor's profile.
     * Enforces clinical eligibility constraints and updates donor availability automatically.
     * 
     * @param donation the Donation model to record
     * @throws ValidationException if validations fail or donor is ineligible
     */
    public void recordDonation(Donation donation) {
        // 1. Basic validation of inputs
        validateDonation(donation);

        // 2. Load and verify donor profile
        Donor donor = donorDAO.findById(donation.getDonorId());
        if (donor == null) {
            throw new ValidationException("Error: Associated donor profile (ID: " + donation.getDonorId() + ") not found.");
        }

        // 3. Double-check medical eligibility (configured gap since last donation)
        if (donor.getLastDonationDate() != null) {
            long daysSinceLastDonation = ChronoUnit.DAYS.between(donor.getLastDonationDate(), donation.getDonationDate());
            int minInterval = ConfigManager.getDonationIntervalDays();
            if (daysSinceLastDonation < minInterval && daysSinceLastDonation >= 0) {
                throw new ValidationException("Donor is ineligible to donate. Minimum " + minInterval + " days required since last donation. " +
                        "Days elapsed: " + daysSinceLastDonation + " (Last Donation: " + donor.getLastDonationDate() + ").");
            }
        }

        // 4. Persist the donation record
        donation.setStatus(Donation.DonationStatus.APPROVED); // Set approved on passing validation checks
        donationDAO.save(donation);

        // 5. Cascade Update Donor Profile: Update availability status and set last donation date
        donor.setLastDonationDate(donation.getDonationDate());
        donor.setAvailabilityStatus(false); // Ineligible for the configured interval
        donorDAO.update(donor);

        System.out.println("[DonationService] Logged donation ID: " + donation.getId() + 
                           " and updated donor ID: " + donor.getId() + " availability to FALSE.");
    }

    /**
     * Retrieves a donation record by its unique ID.
     */
    public Donation getDonationById(int id) {
        return donationDAO.findById(id);
    }

    /**
     * Retrieves all recorded donations.
     */
    public List<Donation> getAllDonations() {
        return donationDAO.findAll();
    }

    /**
     * Retrieves all donations logged by a specific donor.
     */
    public List<Donation> getDonationsByDonor(int donorId) {
        return donationDAO.findByDonorId(donorId);
    }

    /**
     * Retrieves the most recent donations up to a specified limit.
     */
    public List<Donation> getRecentDonations(int limit) {
        return donationDAO.findRecentDonations(limit);
    }

    /**
     * Removes a donation log.
     */
    public void deleteDonation(int id) {
        donationDAO.delete(id);
        System.out.println("[DonationService] Deleted donation log ID: " + id);
    }

    /**
     * Validates input boundaries for donation records.
     */
    private void validateDonation(Donation donation) {
        if (donation == null) {
            throw new ValidationException("Donation record cannot be null.");
        }
        if (donation.getDonorId() <= 0) {
            throw new ValidationException("A valid Donor ID must be associated with the donation.");
        }
        if (donation.getDonationDate() == null) {
            throw new ValidationException("Please specify the donation date.");
        }
        if (donation.getDonationDate().isAfter(LocalDate.now())) {
            throw new ValidationException("Donation date cannot be in the future.");
        }
        if (donation.getVolumeMl() < 50 || donation.getVolumeMl() > 1000) {
            throw new ValidationException("Invalid donation volume (must be between 50ml and 1000ml).");
        }
    }

    public void createPendingDonation(Donation donation) {
        if (donation == null) {
            throw new ValidationException("Donation record cannot be null.");
        }
        if (donation.getDonorId() <= 0) {
            throw new ValidationException("A valid Donor ID must be associated with the donation.");
        }
        if (donation.getDonationDate() == null) {
            throw new ValidationException("Please specify the donation date.");
        }
        donation.setStatus(Donation.DonationStatus.PENDING);
        donationDAO.save(donation);
    }

    public void approvePendingDonation(int donationId) {
        Donation donation = donationDAO.findById(donationId);
        if (donation == null) {
            throw new ValidationException("Pending donation request not found.");
        }
        
        Donor donor = donorDAO.findById(donation.getDonorId());
        if (donor == null) {
            throw new ValidationException("Donor profile not found.");
        }
        
        donation.setStatus(Donation.DonationStatus.APPROVED);
        donationDAO.update(donation);
        
        donor.setLastDonationDate(donation.getDonationDate());
        donor.setAvailabilityStatus(false);
        donorDAO.update(donor);
    }

    public void rejectPendingDonation(int donationId) {
        Donation donation = donationDAO.findById(donationId);
        if (donation == null) {
            throw new ValidationException("Pending donation request not found.");
        }
        donation.setStatus(Donation.DonationStatus.REJECTED);
        donationDAO.update(donation);
    }
}
