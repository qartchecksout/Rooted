package com.rooted.exception;

/**
 * Wraps underlying persistence/JDBC failures at the service boundary.
 */
public class DataAccessException extends AppException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
