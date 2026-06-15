package com.bloodlink.util;

import com.bloodlink.model.User;

/**
 * Utility class responsible for managing the active user session in the application.
 * Provides global in-memory access to the logged-in user profile.
 */
public class SessionManager {

    private static User currentUser;

    // Private constructor to prevent instantiation (Utility Pattern)
    private SessionManager() {}

    /**
     * Starts a new user session.
     * 
     * @param user the authenticated User model
     */
    public static void startSession(User user) {
        currentUser = user;
        System.out.println("[SessionManager] Session started for user: " + user.getUsername() + " (Role: " + user.getRole() + ")");
    }

    /**
     * Clears the current user session (logout).
     */
    public static void cleanSession() {
        if (currentUser != null) {
            System.out.println("[SessionManager] Session cleared for user: " + currentUser.getUsername());
        }
        currentUser = null;
    }

    /**
     * Retrieves the currently logged-in user.
     * 
     * @return the active User model, or null if no user is logged in
     */
    public static User getCurrentUser() {
        return currentUser;
    }

    /**
     * Checks if a session is currently active.
     * 
     * @return true if a user is logged in, false otherwise
     */
    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    /**
     * Alias for {@link #startSession(User)} — sets the current user.
     * Provided for controller compatibility.
     *
     * @param user the authenticated User model
     */
    public static void setCurrentUser(User user) {
        startSession(user);
    }

    /**
     * Alias for {@link #cleanSession()} — clears the current user session.
     * Provided for controller compatibility.
     */
    public static void clearSession() {
        cleanSession();
    }
}
