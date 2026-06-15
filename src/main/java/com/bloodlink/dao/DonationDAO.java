package com.bloodlink.dao;

import com.bloodlink.model.Donation;
import java.util.List;

/**
 * Data Access Object Interface for the Donation entity.
 * Defines persistence contracts for managing blood donation events.
 */
public interface DonationDAO {

    /**
     * Persists a new donation record.
     * 
     * @param donation the Donation model to save
     */
    void save(Donation donation);

    /**
     * Retrieves a donation record by its unique primary key ID.
     * 
     * @param id the donation ID
     * @return the Donation model if found, null otherwise
     */
    Donation findById(int id);

    /**
     * Retrieves all donation events recorded in the system.
     * 
     * @return a List of all Donation records
     */
    List<Donation> findAll();

    /**
     * Retrieves all donation events completed by a specific donor.
     * Used to calculate donor intervals and history.
     * 
     * @param donorId the donor record ID
     * @return a List of Donation records associated with the donor
     */
    List<Donation> findByDonorId(int donorId);

    /**
     * Retrieves the most recent donation events up to a specified limit.
     * Used for dashboard activity feeds.
     * 
     * @param limit maximum number of records to return
     * @return a List of recent Donation records
     */
    List<Donation> findRecentDonations(int limit);

    /**
     * Updates an existing donation record.
     * 
     * @param donation the Donation model with updated fields
     */
    void update(Donation donation);

    /**
     * Deletes a donation record by its unique ID.
     * 
     * @param id the donation ID
     */
    void delete(int id);
}
