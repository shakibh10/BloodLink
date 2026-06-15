package com.bloodlink.engine;

import com.bloodlink.dao.DonorDAO;
import com.bloodlink.dao.BloodRequestDAO;
import com.bloodlink.daoimpl.DonorDAOImpl;
import com.bloodlink.daoimpl.BloodRequestDAOImpl;
import com.bloodlink.model.Donor;
import com.bloodlink.model.BloodRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * SearchEngine provides flexible query capabilities over donors and blood requests.
 * It offers both high‑level DAO‑driven filtered searches and in‑memory utility
 * methods for common UI scenarios (search by name, location, blood group, etc.).
 */
public class SearchEngine {

    private final DonorDAO donorDAO;
    private final BloodRequestDAO bloodRequestDAO;

    /** Default constructor initializing concrete DAO implementations. */
    public SearchEngine() {
        this.donorDAO = new DonorDAOImpl();
        this.bloodRequestDAO = new BloodRequestDAOImpl();
    }

    /** Injectable constructor useful for unit tests. */
    public SearchEngine(DonorDAO donorDAO, BloodRequestDAO bloodRequestDAO) {
        this.donorDAO = donorDAO;
        this.bloodRequestDAO = bloodRequestDAO;
    }

    // ---------------------------------------------------------------------
    // DAO‑driven filtered searches (used by service layer)
    // ---------------------------------------------------------------------
    /**
     * Searches donors using DAO‑provided filters.
     */
    public List<Donor> searchDonors(String bloodGroup, String location, Boolean availability) {
        return donorDAO.searchDonors(bloodGroup, location, availability);
    }

    /**
     * Searches blood requests using DAO‑provided filters.
     */
    public List<BloodRequest> searchRequests(String bloodGroup, String location, BloodRequest.RequestStatus status) {
        return bloodRequestDAO.searchRequests(bloodGroup, location, status);
    }

    /**
     * Global fuzzy search across all donors.
     */
    public List<Donor> globalSearchDonors(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return donorDAO.findAll();
        }
        String lower = keyword.trim().toLowerCase();
        return donorDAO.findAll().stream()
                .filter(d -> d.getFullName().toLowerCase().contains(lower)
                        || d.getLocation().toLowerCase().contains(lower)
                        || d.getBloodGroup().toLowerCase().equalsIgnoreCase(lower)
                        || d.getPhone().contains(lower))
                .collect(Collectors.toList());
    }

    /**
     * Global fuzzy search across all blood requests.
     */
    public List<BloodRequest> globalSearchRequests(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return bloodRequestDAO.findAll();
        }
        String lower = keyword.trim().toLowerCase();
        return bloodRequestDAO.findAll().stream()
                .filter(r -> r.getPatientName().toLowerCase().contains(lower)
                        || r.getLocation().toLowerCase().contains(lower)
                        || r.getBloodGroup().toLowerCase().equalsIgnoreCase(lower)
                        || r.getUrgencyLevel().name().toLowerCase().contains(lower)
                        || r.getStatus().name().toLowerCase().contains(lower))
                .collect(Collectors.toList());
    }

    /** Container for unified global search results. */
    public static class SearchResult {
        private final List<Donor> matchedDonors;
        private final List<BloodRequest> matchedRequests;
        public SearchResult(List<Donor> matchedDonors, List<BloodRequest> matchedRequests) {
            this.matchedDonors = matchedDonors;
            this.matchedRequests = matchedRequests;
        }
        public List<Donor> getMatchedDonors() { return matchedDonors; }
        public List<BloodRequest> getMatchedRequests() { return matchedRequests; }
    }

    /** Executes a combined global search. */
    public SearchResult globalSearch(String keyword) {
        return new SearchResult(globalSearchDonors(keyword), globalSearchRequests(keyword));
    }

    // ---------------------------------------------------------------------
    // In‑memory UI‑friendly search helpers (newly added)
    // ---------------------------------------------------------------------
    /**
     * Retrieves donors whose name contains the given fragment (case‑insensitive).
     */
    public List<Donor> searchByName(String nameFragment) {
        List<Donor> all = donorDAO.findAll();
        if (nameFragment == null || nameFragment.isBlank()) return all;
        String lower = nameFragment.toLowerCase();
        return all.stream()
                .filter(d -> d.getFullName() != null && d.getFullName().toLowerCase().contains(lower))
                .collect(Collectors.toList());
    }

    /**
     * Retrieves donors located in the specified location (case‑insensitive).
     */
    public List<Donor> searchByLocation(String location) {
        List<Donor> all = donorDAO.findAll();
        if (location == null || location.isBlank()) return all;
        String lower = location.toLowerCase();
        return all.stream()
                .filter(d -> d.getLocation() != null && d.getLocation().toLowerCase().contains(lower))
                .collect(Collectors.toList());
    }

    /**
     * Retrieves donors with the exact blood group (e.g., "A+").
     */
    public List<Donor> searchByBloodGroup(String bloodGroup) {
        List<Donor> all = donorDAO.findAll();
        if (bloodGroup == null || bloodGroup.isBlank()) return all;
        String target = bloodGroup.trim().toUpperCase();
        return all.stream()
                .filter(d -> d.getBloodGroup() != null && d.getBloodGroup().equalsIgnoreCase(target))
                .collect(Collectors.toList());
    }

    /**
     * Combined search using optional criteria; null/blank values are ignored.
     */
    public List<Donor> combinedSearch(String nameFragment, String location, String bloodGroup) {
        List<Donor> candidates = donorDAO.findAll();
        if (nameFragment != null && !nameFragment.isBlank()) {
            String lower = nameFragment.toLowerCase();
            candidates = candidates.stream()
                    .filter(d -> d.getFullName() != null && d.getFullName().toLowerCase().contains(lower))
                    .collect(Collectors.toList());
        }
        if (location != null && !location.isBlank()) {
            String lower = location.toLowerCase();
            candidates = candidates.stream()
                    .filter(d -> d.getLocation() != null && d.getLocation().toLowerCase().contains(lower))
                    .collect(Collectors.toList());
        }
        if (bloodGroup != null && !bloodGroup.isBlank()) {
            String target = bloodGroup.trim().toUpperCase();
            candidates = candidates.stream()
                    .filter(d -> d.getBloodGroup() != null && d.getBloodGroup().equalsIgnoreCase(target))
                    .collect(Collectors.toList());
        }
        return new ArrayList<>(candidates);
    }
}
