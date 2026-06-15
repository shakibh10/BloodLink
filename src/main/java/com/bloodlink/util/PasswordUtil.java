package com.bloodlink.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Utility class for secure password hashing and verification using SHA-256.
 * Ensures plain text passwords are never stored or processed raw.
 */
public class PasswordUtil {

    private static final String ALGORITHM = "SHA-256";

    // Private constructor to prevent instantiation (Utility Pattern)
    private PasswordUtil() {}

    /**
     * Hashes a plain text password using the SHA-256 cryptographic algorithm.
     * 
     * @param password the plain-text password to hash
     * @return the 64-character hexadecimal representation of the password hash
     * @throws RuntimeException if the SHA-256 digest algorithm is unavailable in the JVM
     */
    public static String hashPassword(String password) {
        if (password == null) {
            throw new IllegalArgumentException("Password cannot be null.");
        }
        try {
            MessageDigest md = MessageDigest.getInstance(ALGORITHM);
            byte[] hashedBytes = md.digest(password.getBytes());
            
            // Convert byte array to a 64-character hexadecimal string
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashedBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();

        } catch (NoSuchAlgorithmException e) {
            System.err.println("[PasswordUtil] SHA-256 algorithm not supported by JVM: " + e.getMessage());
            throw new RuntimeException("Fatal error: Hashing algorithm SHA-256 not found.", e);
        }
    }

    /**
     * Verifies if a user-entered plain text password matches a stored hashed password.
     * 
     * @param plainPassword the user input password
     * @param hashedPassword the stored SHA-256 hash value from the database
     * @return true if the hashes match, false otherwise
     */
    public static boolean verifyPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || hashedPassword == null) {
            return false;
        }
        String hashedInput = hashPassword(plainPassword);
        return hashedInput.equalsIgnoreCase(hashedPassword);
    }
}
