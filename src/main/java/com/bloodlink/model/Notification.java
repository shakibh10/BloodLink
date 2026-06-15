package com.bloodlink.model;

import java.time.LocalDateTime;

/**
 * Model class representing a notification in the system.
 * Maps to the 'notifications' database table.
 */
public class Notification {

    private int notificationId;
    private int userId;
    private String title;
    private String message;
    private boolean read;
    private String type; // 'EMERGENCY', 'ELIGIBILITY', 'SYSTEM'
    private LocalDateTime createdAt;

    /**
     * No-args constructor.
     */
    public Notification() {}

    /**
     * Constructor used when creating a new notification to insert into the database.
     */
    public Notification(int userId, String title, String message, String type) {
        this.userId = userId;
        this.title = title;
        this.message = message;
        this.type = type;
        this.read = false;
        this.createdAt = LocalDateTime.now();
    }

    /**
     * Full constructor mapping all database fields (used when retrieving from DB).
     */
    public Notification(int notificationId, int userId, String title, String message, boolean read, String type, LocalDateTime createdAt) {
        this.notificationId = notificationId;
        this.userId = userId;
        this.title = title;
        this.message = message;
        this.read = read;
        this.type = type;
        this.createdAt = createdAt;
    }

    // Getters and Setters

    public int getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(int notificationId) {
        this.notificationId = notificationId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "Notification{" +
                "notificationId=" + notificationId +
                ", userId=" + userId +
                ", title='" + title + '\'' +
                ", message='" + message + '\'' +
                ", read=" + read +
                ", type='" + type + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
