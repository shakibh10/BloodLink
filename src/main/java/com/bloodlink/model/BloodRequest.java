package com.bloodlink.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Model class representing a blood request in the BloodLink system.
 * Maps to the 'blood_requests' table in the database.
 */
public class BloodRequest {

    /**
     * Enumeration representing the urgency levels of blood requests.
     */
    public enum UrgencyLevel {
        NORMAL,
        URGENT,
        CRITICAL
    }

    /**
     * Enumeration representing the states of a blood request lifecycle.
     */
    public enum RequestStatus {
        PENDING,
        MATCHED,
        COMPLETED,
        CANCELLED
    }

    private int id;
    private int seekerId;
    private String patientName;
    private String bloodGroup;
    private String location;
    private UrgencyLevel urgencyLevel = UrgencyLevel.NORMAL;
    private RequestStatus status = RequestStatus.PENDING;
    private LocalDateTime requestedAt;
    private LocalDate requiredDate;
    private String acceptedBy = "—";

    // Default Constructor
    public BloodRequest() {}

    // Constructor without ID and requestedAt (Used when creating new requests)
    public BloodRequest(int seekerId, String patientName, String bloodGroup, String location, 
                        UrgencyLevel urgencyLevel, RequestStatus status, LocalDate requiredDate) {
        this.seekerId = seekerId;
        this.patientName = patientName;
        this.bloodGroup = bloodGroup;
        this.location = location;
        this.urgencyLevel = urgencyLevel;
        this.status = status;
        this.requiredDate = requiredDate;
    }

    // Full Parameterized Constructor (Used by DAO layer when mapping from Database results)
    public BloodRequest(int id, int seekerId, String patientName, String bloodGroup, String location, 
                        UrgencyLevel urgencyLevel, RequestStatus status, LocalDateTime requestedAt, LocalDate requiredDate) {
        this.id = id;
        this.seekerId = seekerId;
        this.patientName = patientName;
        this.bloodGroup = bloodGroup;
        this.location = location;
        this.urgencyLevel = urgencyLevel;
        this.status = status;
        this.requestedAt = requestedAt;
        this.requiredDate = requiredDate;
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getSeekerId() {
        return seekerId;
    }

    public void setSeekerId(int seekerId) {
        this.seekerId = seekerId;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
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

    public UrgencyLevel getUrgencyLevel() {
        return urgencyLevel;
    }

    public void setUrgencyLevel(UrgencyLevel urgencyLevel) {
        this.urgencyLevel = urgencyLevel;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    public LocalDate getRequiredDate() {
        return requiredDate;
    }

    public void setRequiredDate(LocalDate requiredDate) {
        this.requiredDate = requiredDate;
    }

    @Override
    public String toString() {
        return "BloodRequest{" +
                "id=" + id +
                ", seekerId=" + seekerId +
                ", patientName='" + patientName + '\'' +
                ", bloodGroup='" + bloodGroup + '\'' +
                ", location='" + location + '\'' +
                ", urgencyLevel=" + urgencyLevel +
                ", status=" + status +
                ", requestedAt=" + requestedAt +
                ", requiredDate=" + requiredDate +
                '}';
    }

    public String getAcceptedBy() {
        return acceptedBy;
    }

    public void setAcceptedBy(String acceptedBy) {
        this.acceptedBy = acceptedBy;
    }
}
