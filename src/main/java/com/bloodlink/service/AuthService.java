package com.bloodlink.service;

import com.bloodlink.dao.UserDAO;
import com.bloodlink.daoimpl.UserDAOImpl;
import com.bloodlink.exception.AuthenticationException;
import com.bloodlink.exception.ValidationException;
import com.bloodlink.model.User;
import com.bloodlink.util.PasswordUtil;
import com.bloodlink.util.SessionManager;

/**
 * Service class handling business logic for authentication, including
 * user registration, login verification, validation, and session teardown.
 *
 * Admin access is secured via hardcoded credentials and does NOT go through
 * the database. Admin accounts cannot be registered through the signup flow.
 */
public class AuthService {

    // ── Admin Credentials (hardcoded – never stored in DB) ──────────────────
    // To change the admin password, update ADMIN_PASSWORD_HASH below.
    // Generate the hash by running: PasswordUtil.hashPassword("your_new_password")
    private static final String ADMIN_USERNAME      = "bloodlink_admin";
    private static final String ADMIN_PASSWORD_HASH = PasswordUtil.hashPassword("Admin@2025!");
    private static final int    ADMIN_FIXED_ID      = -1; // sentinel ID for hardcoded admin

    private final UserDAO userDAO;

    public AuthService() {
        this.userDAO = new UserDAOImpl();
    }

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    /**
     * Registers a new user. ADMIN role is explicitly blocked here.
     * Only DONOR and SEEKER roles can be registered through the signup flow.
     */
    public User register(String username, String password, String email, User.Role role) {
        if (username == null || username.trim().isEmpty()) {
            throw new ValidationException("Username cannot be empty.");
        }
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters long.");
        }
        if (email == null || !email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            throw new ValidationException("Please enter a valid email address.");
        }
        if (role == null) {
            throw new ValidationException("User role must be specified.");
        }

        // Block admin self-registration entirely
        if (role == User.Role.ADMIN) {
            throw new ValidationException("Admin accounts cannot be created through registration.");
        }

        username = username.trim();
        email    = email.trim();

        if (userDAO.findByUsername(username) != null) {
            throw new AuthenticationException("Username '" + username + "' is already taken.");
        }
        if (userDAO.findByEmail(email) != null) {
            throw new AuthenticationException("Email '" + email + "' is already registered.");
        }

        String hashedPassword = PasswordUtil.hashPassword(password);
        User newUser = new User(username, hashedPassword, role, email);
        userDAO.save(newUser);

        System.out.println("[AuthService] Registered user: " + username);
        return newUser;
    }

    /**
     * Authenticates a user. Admin credentials are validated against the
     * hardcoded secret and never touch the database.
     */
    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty()) {
            throw new ValidationException("Username cannot be empty.");
        }
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password cannot be empty.");
        }

        username = username.trim();

        // ── Admin hardcoded credential check ──────────────────────────────────
        if (username.equals(ADMIN_USERNAME)) {
            if (!PasswordUtil.verifyPassword(password, ADMIN_PASSWORD_HASH)) {
                throw new AuthenticationException("Invalid username or password.");
            }
            // Build a transient admin User object (not from DB)
            User adminUser = new User(ADMIN_USERNAME, ADMIN_PASSWORD_HASH, User.Role.ADMIN, "admin@bloodlink.internal");
            adminUser.setId(ADMIN_FIXED_ID);
            SessionManager.startSession(adminUser);
            System.out.println("[AuthService] Admin logged in.");
            return adminUser;
        }

        // ── Regular user DB-backed authentication ─────────────────────────────
        User user = userDAO.findByUsername(username);
        if (user == null) {
            throw new AuthenticationException("Invalid username or password.");
        }
        if (!PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            throw new AuthenticationException("Invalid username or password.");
        }

        // Block users who somehow have ADMIN role stored in DB (safety net)
        if (user.getRole() == User.Role.ADMIN) {
            throw new AuthenticationException("Invalid username or password.");
        }

        SessionManager.startSession(user);
        System.out.println("[AuthService] User logged in: " + username);
        return user;
    }

    public void logout() {
        SessionManager.cleanSession();
    }

    public User getCurrentUser() {
        return SessionManager.getCurrentUser();
    }

    public boolean isLoggedIn() {
        return SessionManager.isLoggedIn();
    }
}
