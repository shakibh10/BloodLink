package com.bloodlink.model;

import java.time.LocalDateTime;

/**
 * Model class representing a system audit log.
 * Maps to the 'activity_logs' database table.
 */
public class ActivityLog {

    private int id;
    private String username;
    private String actionType; // 'LOGIN', 'REGISTER', 'DONATION_RECORD', etc.
    private String description;
    private LocalDateTime timestamp;

    /**
     * No-args constructor.
     */
    public ActivityLog() {}

    /**
     * Constructor used when logging a new action to insert into the database.
     */
    public ActivityLog(String username, String actionType, String description) {
        this.username = username;
        this.actionType = actionType;
        this.description = description;
        this.timestamp = LocalDateTime.now();
    }

    /**
     * Full constructor mapping all database fields (used when retrieving from DB).
     */
    public ActivityLog(int id, String username, String actionType, String description, LocalDateTime timestamp) {
        this.id = id;
        this.username = username;
        this.actionType = actionType;
        this.description = description;
        this.timestamp = timestamp;
    }

    // Getters and Setters

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    @Override
    public String toString() {
        return "ActivityLog{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", actionType='" + actionType + '\'' +
                ", description='" + description + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}
