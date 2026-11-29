package com.rooted.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Synchronizer-token CSRF protection utility.
 * Stores a per-session cryptographically random token and validates submissions
 * using constant-time comparison.
 */
public final class CsrfUtil {

    public static final String SESSION_ATTR = "csrfToken";
    public static final String PARAM_NAME = "csrfToken";
    public static final String HEADER_NAME = "X-CSRF-Token";

    private static final int TOKEN_BYTE_LENGTH = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private CsrfUtil() {}

    /**
     * Returns the session's CSRF token, generating and storing one if absent.
     */
    public static String getOrCreateToken(HttpSession session) {
        if (session == null) {
            return null;
        }
        synchronized (session) {
            Object existing = session.getAttribute(SESSION_ATTR);
            if (existing instanceof String token && !token.isBlank()) {
                return token;
            }
            return rotateToken(session);
        }
    }

    /**
     * Generates and stores a fresh CSRF token on the given session.
     */
    public static String rotateToken(HttpSession session) {
        if (session == null) {
            return null;
        }
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_ATTR, token);
        return token;
    }

    /**
     * Validates that the incoming request carries a CSRF token matching the session token.
     */
    public static boolean isValid(HttpServletRequest request) {
        if (request == null) {
            return false;
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }

        Object attr = session.getAttribute(SESSION_ATTR);
        if (!(attr instanceof String expected) || expected.isBlank()) {
            return false;
        }

        String provided = request.getParameter(PARAM_NAME);
        if (provided == null || provided.isBlank()) {
            provided = request.getHeader(HEADER_NAME);
        }
        if (provided == null || provided.isBlank()) {
            return false;
        }

        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.trim().getBytes(StandardCharsets.UTF_8)
        );
    }
}
