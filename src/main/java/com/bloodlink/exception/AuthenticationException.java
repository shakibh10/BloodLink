package com.bloodlink.exception;

/**
 * Custom unchecked exception thrown when security, login, or access clearances fail.
 */
public class AuthenticationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new AuthenticationException with a specified detail message.
     * 
     * @param message description of the authentication failure
     */
    public AuthenticationException(String message) {
        super(message);
    }
}
