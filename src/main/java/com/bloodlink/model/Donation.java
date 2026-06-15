package com.bloodlink.model;

import java.time.LocalDate;

/**
 * Model class representing a blood Donation event in the BloodLink system.
 * Maps to the 'donations' table in the database.
 */
public class Donation {

    /**
     * Enumeration representing the validation status of a donation event.
     */
    public enum DonationStatus {
        PENDING,
        APPROVED,
        REJECTED
    }

    private int id;
    private int donorId;
    private Integer bloodRequestId; // Nullable if the donation is a general/walk-in contribution
    private LocalDate donationDate;
    private int volumeMl = 450; // Standard single unit donation volume
    private DonationStatus status = DonationStatus.APPROVED;

    // Default Constructor
    public Donation() {}

    // Constructor without ID (Used when creating new donation records)
    public Donation(int donorId, Integer bloodRequestId, LocalDate donationDate, int volumeMl, DonationStatus status) {
        this.donorId = donorId;
        this.bloodRequestId = bloodRequestId;
        this.donationDate = donationDate;
        this.volumeMl = volumeMl;
        this.status = status;
    }

    // Full Parameterized Constructor (Used by DAO layer when mapping from Database results)
    public Donation(int id, int donorId, Integer bloodRequestId, LocalDate donationDate, int volumeMl, DonationStatus status) {
        this.id = id;
        this.donorId = donorId;
        this.bloodRequestId = bloodRequestId;
        this.donationDate = donationDate;
        this.volumeMl = volumeMl;
        this.status = status;
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getDonorId() {
        return donorId;
    }

    public void setDonorId(int donorId) {
        this.donorId = donorId;
    }

    public Integer getBloodRequestId() {
        return bloodRequestId;
    }

    public void setBloodRequestId(Integer bloodRequestId) {
        this.bloodRequestId = bloodRequestId;
    }

    public LocalDate getDonationDate() {
        return donationDate;
    }

    public void setDonationDate(LocalDate donationDate) {
        this.donationDate = donationDate;
    }

    public int getVolumeMl() {
        return volumeMl;
    }

    public void setVolumeMl(int volumeMl) {
        this.volumeMl = volumeMl;
    }

    public DonationStatus getStatus() {
        return status;
    }

    public void setStatus(DonationStatus status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "Donation{" +
                "id=" + id +
                ", donorId=" + donorId +
                ", bloodRequestId=" + bloodRequestId +
                ", donationDate=" + donationDate +
                ", volumeMl=" + volumeMl +
                ", status=" + status +
                '}';
    }
}
