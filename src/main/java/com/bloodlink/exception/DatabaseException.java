package com.bloodlink.exception;

/**
 * Custom unchecked exception thrown when database operations encounter errors.
 * Wraps checked SQLExceptions to preserve clean method signatures in higher layers.
 */
public class DatabaseException extends RuntimeException {

    /**
     * Constructs a new DatabaseException with a specified detail message.
     * 
     * @param message description of the error
     */
    public static final long serialVersionUID = 1L;

    public DatabaseException(String message) {
        super(message);
    }

    /**
     * Constructs a new DatabaseException with a specified detail message and cause.
     * 
     * @param message description of the error
     * @param cause original exception (e.g. SQLException) causing this error
     */
    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
