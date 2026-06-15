package com.bloodlink.service;

import com.bloodlink.dao.BloodRequestDAO;
import com.bloodlink.dao.DonorDAO;
import com.bloodlink.daoimpl.BloodRequestDAOImpl;
import com.bloodlink.daoimpl.DonorDAOImpl;
import com.bloodlink.engine.MatchingEngine;
import com.bloodlink.engine.EligibilityChecker;
import com.bloodlink.exception.DatabaseException;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.BloodRequest;
import com.bloodlink.model.Donor;

import java.util.Collections;
import java.util.List;

/**
 * Service class coordinating blood donor matching logic.
 * Connects the MatchingEngine and EligibilityChecker with the persistence layer.
 */
public class MatchingService {

    private final BloodRequestDAO requestDAO;
    private final DonorDAO donorDAO;
    private final MatchingEngine matchingEngine;
    private final EligibilityChecker eligibilityChecker;

    /**
     * Default constructor initializing DAOs and Engines.
     */
    public MatchingService() {
        this.requestDAO = new BloodRequestDAOImpl();
        this.donorDAO = new DonorDAOImpl();
        this.matchingEngine = new MatchingEngine(this.donorDAO);
        this.eligibilityChecker = new EligibilityChecker(this.donorDAO);
    }

    /**
     * Injectable constructor for testing.
     */
    public MatchingService(BloodRequestDAO requestDAO, DonorDAO donorDAO, 
                           MatchingEngine matchingEngine, EligibilityChecker eligibilityChecker) {
        this.requestDAO = requestDAO;
        this.donorDAO = donorDAO;
        this.matchingEngine = matchingEngine;
        this.eligibilityChecker = eligibilityChecker;
    }

    /**
     * Finds and ranks eligible, compatible donors for a specific blood request ID.
     *
     * @param requestId the ID of the blood request
     * @return a sorted List of matched Donors, or an empty list if none found
     * @throws DatabaseException if a database error occurs
     */
    public List<Donor> getMatchedDonorsForRequest(int requestId) {
        BloodRequest request = requestDAO.findById(requestId);
        if (request == null) {
            throw new ValidationException("Blood request with ID " + requestId + " not found.");
        }

        // Only search matches for pending or in-progress requests
        if (request.getStatus() == BloodRequest.RequestStatus.COMPLETED) {
            return Collections.emptyList();
        }

        return matchingEngine.findMatchingDonors(request);
    }

    /**
     * Scans the database and updates availability flags for all donors whose eligibility
     * has changed based on the 90-day donation interval rules.
     *
     * @return the number of donor profiles updated
     */
    public int updateStaleDonorEligibility() {
        return eligibilityChecker.scanAndUpdateEligibility();
    }

    /**
     * Helper method to determine compatibility between two blood groups.
     */
    public boolean isCompatible(String donorGroup, String recipientGroup) {
        return matchingEngine.isCompatible(donorGroup, recipientGroup);
    }
}
