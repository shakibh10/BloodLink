package com.bloodlink.dao;

import com.bloodlink.model.BloodRequest;
import java.util.List;

/**
 * Data Access Object Interface for the BloodRequest entity.
 * Defines persistence contracts for managing blood requests.
 */
public interface BloodRequestDAO {

    /**
     * Persists a new blood request record.
     * 
     * @param request the BloodRequest model to save
     */
    void save(BloodRequest request);

    /**
     * Retrieves a blood request by its unique primary key ID.
     * 
     * @param id the request ID
     * @return the BloodRequest model if found, null otherwise
     */
    BloodRequest findById(int id);

    /**
     * Retrieves all blood requests submitted by a specific seeker user ID.
     * 
     * @param seekerId the user ID of the requester
     * @return a List of BloodRequest profiles
     */
    List<BloodRequest> findBySeekerId(int seekerId);

    /**
     * Retrieves the complete history of all blood requests in the system.
     * 
     * @return a List of all BloodRequests
     */
    List<BloodRequest> findAll();

    /**
     * Retrieves all active requests currently in PENDING state.
     * 
     * @return a List of pending BloodRequests
     */
    List<BloodRequest> findPendingRequests();

    /**
     * Performs an advanced filter query for blood requests.
     * 
     * @param bloodGroup optional blood group filter (null or empty to ignore)
     * @param location optional location filter (null or empty to ignore)
     * @param status optional status filter (null to ignore)
     * @return a List of matching BloodRequests
     */
    List<BloodRequest> searchRequests(String bloodGroup, String location, BloodRequest.RequestStatus status);

    /**
     * Updates an existing blood request record.
     * 
     * @param request the BloodRequest model to update
     */
    void update(BloodRequest request);

    /**
     * Deletes a blood request record by its unique ID.
     * 
     * @param id the request ID
     */
    void delete(int id);
}
