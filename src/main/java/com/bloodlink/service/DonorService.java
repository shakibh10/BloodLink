package com.bloodlink.service;

import com.bloodlink.dao.DonorDAO;
import com.bloodlink.daoimpl.UserDAOImpl;
import com.bloodlink.daoimpl.DonorDAOImpl;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.Donor;
import com.bloodlink.util.ConfigManager;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Service class implementing business rules for donor records,
 * including validation constraints and donation interval calculations.
 */
public class DonorService {

    private final DonorDAO donorDAO;

    /**
     * Default constructor initializing concrete JDBC DAO implementations.
     */
    public DonorService() {
        this.donorDAO = new DonorDAOImpl();
    }

    /**
     * Injectable constructor for mock DAOs during testing.
     * 
     * @param donorDAO the donor data access object
     */
    public DonorService(DonorDAO donorDAO) {
        this.donorDAO = donorDAO;
    }

    /**
     * Creates a new donor profile in the database after validating fields.
     * 
     * @param donor the Donor details to create
     * @throws ValidationException if input validation rules are violated
     */
    public void createDonor(Donor donor) {
        validateDonor(donor);
        
        // Check eligibility and auto-update availability status before saving
        boolean isEligible = calculateEligibility(donor);
        donor.setAvailabilityStatus(isEligible);

        donorDAO.save(donor);
        System.out.println("[DonorService] Created donor record for: " + donor.getFullName());
    }

    /**
     * Retrieves a donor by their unique record ID.
     */
    public Donor getDonorById(int id) {
        return donorDAO.findById(id);
    }

    /**
     * Retrieves a donor profile linked to a system user account.
     */
    public Donor getDonorByUserId(int userId) {
        return donorDAO.findByUserId(userId);
    }

    /**
     * Retrieves the complete roster of blood donors.
     */
    public List<Donor> getAllDonors() {
        return donorDAO.findAll();
    }

    /**
     * Filters and searches donors using dynamic criteria.
     */
    public List<Donor> searchDonors(String bloodGroup, String location, Boolean availability) {
        return donorDAO.searchDonors(bloodGroup, location, availability);
    }

    /**
     * Updates an existing donor record after re-validating fields.
     * 
     * @param donor the Donor details to update
     * @throws ValidationException if input validation rules are violated
     */
    public void updateDonor(Donor donor) {
        validateDonor(donor);

        // Recheck eligibility and enforce status update
        boolean isEligible = calculateEligibility(donor);
        donor.setAvailabilityStatus(isEligible);

        donorDAO.update(donor);
        System.out.println("[DonorService] Updated donor record ID: " + donor.getId());
    }

    /**
     * Deletes a donor record by ID.
     */
    public void deleteDonor(int id) {
        donorDAO.delete(id);
        System.out.println("[DonorService] Deleted donor ID: " + id);
    }

    /**
     * Checks if a donor is eligible to donate blood based on their last donation date.
     * Must have a minimum gap of 90 days.
     * 
     * @param donor the Donor to evaluate
     * @return true if eligible, false otherwise
     */
    public boolean isEligibleToDonate(Donor donor) {
        return calculateEligibility(donor);
    }

    /**
     * Evaluates if a donor is eligible based on the configured interval requirement.
     */
    private boolean calculateEligibility(Donor donor) {
        if (donor.getLastDonationDate() == null) {
            return true; // No record of previous donations; eligible by default
        }

        LocalDate lastDonation = donor.getLastDonationDate();
        LocalDate today = LocalDate.now();

        // Calculate days elapsed between last donation and today
        long daysBetween = ChronoUnit.DAYS.between(lastDonation, today);
        return daysBetween >= ConfigManager.getDonationIntervalDays();
    }

    /**
     * Validates fields for donor records.
     * 
     * @param donor the Donor model to check
     * @throws ValidationException if fields are empty or invalid
     */
    private void validateDonor(Donor donor) {
        if (donor == null) {
            throw new ValidationException("Donor record cannot be null.");
        }
        if (donor.getFullName() == null || donor.getFullName().trim().isEmpty()) {
            throw new ValidationException("Donor full name cannot be empty.");
        }
        if (donor.getBloodGroup() == null || !donor.getBloodGroup().matches("^(A|B|AB|O)[+-]$")) {
            throw new ValidationException("Invalid blood group. Must be A+, A-, B+, B-, AB+, AB-, O+, or O-.");
        }
        if (donor.getLocation() == null || donor.getLocation().trim().isEmpty()) {
            throw new ValidationException("Donor location cannot be empty.");
        }
        if (donor.getPhone() == null || donor.getPhone().trim().length() < 8) {
            throw new ValidationException("Please enter a valid phone number (at least 8 digits).");
        }
        
        // Ensure last donation date cannot be in the future
        if (donor.getLastDonationDate() != null && donor.getLastDonationDate().isAfter(LocalDate.now())) {
            throw new ValidationException("Last donation date cannot be in the future.");
        }
    }
}
