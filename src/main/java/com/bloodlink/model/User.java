package com.bloodlink.model;

import java.time.LocalDateTime;

/**
 * Model class representing a User in the BloodLink system.
 * Maps to the 'users' table in the database.
 */
public class User {

    /**
     * Enumeration representing access roles within BloodLink.
     */
    public enum Role {
        ADMIN,
        DONOR,
        SEEKER
    }

    private int id;
    private String username;
    private String passwordHash;
    private Role role;
    private String email;
    private LocalDateTime createdAt;

    // Default Constructor (Required for frameworks / flexibility)
    public User() {}

    // Parameterized Constructor for creating new users (without ID/timestamp)
    public User(String username, String passwordHash, Role role, String email) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.email = email;
    }

    // Full Parameterized Constructor (Used by DAO layer when mapping from Database results)
    public User(int id, String username, String passwordHash, Role role, String email, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.email = email;
        this.createdAt = createdAt;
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

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", role=" + role +
                ", email='" + email + '\'' +
                ", createdAt=" + createdAt +
                '}'; // passwordHash omitted for safety
    }
}
