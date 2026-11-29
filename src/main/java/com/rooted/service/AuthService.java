package com.rooted.service;

import com.rooted.model.User;

/**
 * Service interface for member authentication and registration.
 */
public interface AuthService extends Service {

    /**
     * Authenticates a member by username or email and plain-text password.
     */
    User authenticate(String usernameOrEmail, String password);

    /**
     * Validates, hashes password, and registers a new community member.
     */
    User register(String username, String email, String password, String confirmPassword, String bio);
}
