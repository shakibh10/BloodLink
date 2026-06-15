package com.bloodlink.dao;

import com.bloodlink.model.Donor;
import java.util.List;

/**
 * Data Access Object Interface for the Donor entity.
 * Defines persistence contracts for managing blood donor records.
 */
public interface DonorDAO {

    /**
     * Persists a new donor record.
     * 
     * @param donor the Donor model to save
     */
    void save(Donor donor);

    /**
     * Retrieves a donor by their unique primary key ID.
     * 
     * @param id the donor ID
     * @return the Donor model if found, null otherwise
     */
    Donor findById(int id);

    /**
     * Retrieves a donor linked to a specific user account ID.
     * 
     * @param userId the system user ID
     * @return the Donor model if found, null otherwise
     */
    Donor findByUserId(int userId);

    /**
     * Retrieves all donor records from the database.
     * 
     * @return a List of all Donor profiles
     */
    List<Donor> findAll();

    /**
     * Retrieves all donor records matching a specific blood group.
     * 
     * @param bloodGroup the blood group string (e.g., "O+", "A-")
     * @return a List of matching Donor profiles
     */
    List<Donor> findByBloodGroup(String bloodGroup);

    /**
     * Performs an advanced search for donors using dynamic filters.
     * 
     * @param bloodGroup optional blood group filter (null or empty to ignore)
     * @param location optional location filter (null or empty to ignore)
     * @param availability optional availability status filter (null to ignore)
     * @return a List of donors matching all specified criteria
     */
    List<Donor> searchDonors(String bloodGroup, String location, Boolean availability);

    /**
     * Updates an existing donor record.
     * 
     * @param donor the Donor model with updated fields
     */
    void update(Donor donor);

    /**
     * Deletes a donor record by their unique ID.
     * 
     * @param id the donor ID
     */
    void delete(int id);
}
