package com.rooted.exception;

/**
 * Thrown when a requested domain resource (forum, thread, journal, user) cannot be found.
 */
public class ResourceNotFoundException extends AppException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
