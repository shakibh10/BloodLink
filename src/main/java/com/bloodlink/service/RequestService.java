package com.bloodlink.service;

import com.bloodlink.dao.BloodRequestDAO;
import com.bloodlink.daoimpl.BloodRequestDAOImpl;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.BloodRequest;

import java.time.LocalDate;
import java.util.List;

/**
 * Service class implementing business rules for managing blood requests,
 * including validations, dates checks, and lifecycle state changes.
 */
public class RequestService {

    private final BloodRequestDAO requestDAO;

    /**
     * Default constructor initializing concrete JDBC DAO implementations.
     */
    public RequestService() {
        this.requestDAO = new BloodRequestDAOImpl();
    }

    /**
     * Constructor allowing injection of custom/mock DAO implementation (for unit testing).
     * 
     * @param requestDAO the blood request data access object
     */
    public RequestService(BloodRequestDAO requestDAO) {
        this.requestDAO = requestDAO;
    }

    /**
     * Submits a new blood request to the system after validating fields.
     * 
     * @param request the BloodRequest model to submit
     * @throws ValidationException if input validations fail
     */
    public void createRequest(BloodRequest request) {
        validateRequest(request);
        
        // Ensure new requests always start in PENDING state
        request.setStatus(BloodRequest.RequestStatus.PENDING);
        
        requestDAO.save(request);
        System.out.println("[RequestService] Submitted request for patient: " + request.getPatientName());
    }

    /**
     * Retrieves a blood request by its unique primary key ID.
     */
    public BloodRequest getRequestById(int id) {
        return requestDAO.findById(id);
    }

    /**
     * Retrieves all blood requests submitted by a specific seeker.
     */
    public List<BloodRequest> getRequestsBySeeker(int seekerId) {
        return requestDAO.findBySeekerId(seekerId);
    }

    /**
     * Retrieves all blood requests in the system.
     */
    public List<BloodRequest> getAllRequests() {
        return requestDAO.findAll();
    }

    /**
     * Retrieves all active requests currently in PENDING state.
     */
    public List<BloodRequest> getPendingRequests() {
        return requestDAO.findPendingRequests();
    }

    /**
     * Performs an advanced filter query for requests.
     */
    public List<BloodRequest> searchRequests(String bloodGroup, String location, BloodRequest.RequestStatus status) {
        return requestDAO.searchRequests(bloodGroup, location, status);
    }

    /**
     * Updates an existing blood request.
     * 
     * @param request the BloodRequest model with updated fields
     * @throws ValidationException if input validations fail
     */
    public void updateRequest(BloodRequest request) {
        validateRequest(request);
        requestDAO.update(request);
        System.out.println("[RequestService] Updated request ID: " + request.getId());
    }

    /**
     * Deletes a blood request record from the database.
     */
    public void deleteRequest(int id) {
        requestDAO.delete(id);
        System.out.println("[RequestService] Deleted request ID: " + id);
    }

    /**
     * Cancels an active blood request.
     * 
     * @param id the request ID to cancel
     * @throws ValidationException if request is not found
     */
    public void cancelRequest(int id) {
        BloodRequest request = requestDAO.findById(id);
        if (request == null) {
            throw new ValidationException("Error: Blood request not found.");
        }
        
        request.setStatus(BloodRequest.RequestStatus.CANCELLED);
        requestDAO.update(request);
        System.out.println("[RequestService] Request ID: " + id + " has been CANCELLED.");
    }

    /**
     * Marks a blood request as completed (blood successfully received).
     * 
     * @param id the request ID to complete
     * @throws ValidationException if request is not found
     */
    public void completeRequest(int id) {
        BloodRequest request = requestDAO.findById(id);
        if (request == null) {
            throw new ValidationException("Error: Blood request not found.");
        }

        request.setStatus(BloodRequest.RequestStatus.COMPLETED);
        requestDAO.update(request);
        System.out.println("[RequestService] Request ID: " + id + " has been COMPLETED.");
    }

    /**
     * Validates input values for blood requests.
     * 
     * @param request the BloodRequest model to validate
     * @throws ValidationException if validations fail
     */
    private void validateRequest(BloodRequest request) {
        if (request == null) {
            throw new ValidationException("Request record cannot be null.");
        }
        if (request.getSeekerId() <= 0) {
            throw new ValidationException("A valid Seeker ID must be associated with the request.");
        }
        if (request.getPatientName() == null || request.getPatientName().trim().isEmpty()) {
            throw new ValidationException("Patient name cannot be empty.");
        }
        if (request.getBloodGroup() == null || !request.getBloodGroup().matches("^(A|B|AB|O)[+-]$")) {
            throw new ValidationException("Invalid blood group. Must be A+, A-, B+, B-, AB+, AB-, O+, or O-.");
        }
        if (request.getLocation() == null || request.getLocation().trim().isEmpty()) {
            throw new ValidationException("Request location cannot be empty.");
        }
        if (request.getRequiredDate() == null) {
            throw new ValidationException("Please specify a required date.");
        }
        
        // Prevent creating requests with dates in the past
        if (request.getRequiredDate().isBefore(LocalDate.now())) {
            throw new ValidationException("The required date cannot be in the past.");
        }
    }
}
