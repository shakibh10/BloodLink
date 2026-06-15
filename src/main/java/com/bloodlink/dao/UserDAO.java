package com.bloodlink.dao;

import com.bloodlink.model.User;

/**
 * Data Access Object Interface for the User entity.
 * Defines the database contract for performing CRUD operations on users.
 */
public interface UserDAO {

    /**
     * Persists a new user record into the database.
     * 
     * @param user the User model to save
     */
    void save(User user);

    /**
     * Retrieves a user by their unique primary key ID.
     * 
     * @param id the user ID
     * @return the User model if found, null otherwise
     */
    User findById(int id);

    /**
     * Retrieves a user by their unique username (used during login and registration checks).
     * 
     * @param username the username to find
     * @return the User model if found, null otherwise
     */
    User findByUsername(String username);

    /**
     * Retrieves a user by their unique email (used to prevent duplicate email registrations).
     * 
     * @param email the email to find
     * @return the User model if found, null otherwise
     */
    User findByEmail(String email);

    /**
     * Updates an existing user record in the database.
     * 
     * @param user the User model with updated fields
     */
    void update(User user);

    /**
     * Deletes a user record by their unique ID.
     * 
     * @param id the user ID
     */
    void delete(int id);
}
