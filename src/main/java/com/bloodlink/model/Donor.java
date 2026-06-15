package com.bloodlink.model;

import java.time.LocalDate;

/**
 * Model class representing a blood Donor in the BloodLink system.
 * Maps to the 'donors' table in the database.
 */
public class Donor {

    private int id;
    private Integer userId;
    private String fullName;
    private String bloodGroup;
    private String location;
    private String phone;
    private boolean availabilityStatus = true;
    private LocalDate lastDonationDate;
    private String profilePicturePath; // local file path to profile image

    // Default Constructor
    public Donor() {}

    // Constructor without ID and lastDonationDate (Used for creation of new donors)
    public Donor(Integer userId, String fullName, String bloodGroup, String location, String phone, boolean availabilityStatus) {
        this.userId = userId;
        this.fullName = fullName;
        this.bloodGroup = bloodGroup;
        this.location = location;
        this.phone = phone;
        this.availabilityStatus = availabilityStatus;
    }

    // Full Parameterized Constructor (Used by DAO layer when mapping from Database results)
    public Donor(int id, Integer userId, String fullName, String bloodGroup, String location, String phone, boolean availabilityStatus, LocalDate lastDonationDate, String profilePicturePath) {
        this.id = id;
        this.userId = userId;
        this.fullName = fullName;
        this.bloodGroup = bloodGroup;
        this.location = location;
        this.phone = phone;
        this.availabilityStatus = availabilityStatus;
        this.lastDonationDate = lastDonationDate;
        this.profilePicturePath = profilePicturePath;
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getBloodGroup() {
        return bloodGroup;
    }

    public void setBloodGroup(String bloodGroup) {
        this.bloodGroup = bloodGroup;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isAvailabilityStatus() {
        return availabilityStatus;
    }

    public void setAvailabilityStatus(boolean availabilityStatus) {
        this.availabilityStatus = availabilityStatus;
    }

    public LocalDate getLastDonationDate() {
        return lastDonationDate;
    }

    public void setLastDonationDate(LocalDate lastDonationDate) {
        this.lastDonationDate = lastDonationDate;
    }

    public String getProfilePicturePath() {
        return profilePicturePath;
    }

    public void setProfilePicturePath(String profilePicturePath) {
        this.profilePicturePath = profilePicturePath;
    }

    @Override
    public String toString() {
        return "Donor{" +
                "id=" + id +
                ", userId=" + userId +
                ", fullName='" + fullName + '\'' +
                ", bloodGroup='" + bloodGroup + '\'' +
                ", location='" + location + '\'' +
                ", phone='" + phone + '\'' +
                ", availabilityStatus=" + availabilityStatus +
                ", lastDonationDate=" + lastDonationDate +
                ", profilePicturePath='" + profilePicturePath + '\'' +
                '}';
    }
}
