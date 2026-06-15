package com.bloodlink.exception;

/**
 * Custom unchecked exception thrown when business validation checks fail.
 * Usually indicates user input errors that should be displayed in the UI.
 */
public class ValidationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new ValidationException with a specified detail message.
     * 
     * @param message user-friendly description of the validation failure
     */
    public ValidationException(String message) {
        super(message);
    }
}
