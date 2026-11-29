package com.rooted.util;

import jakarta.servlet.http.HttpServletRequest;

import java.net.URI;
import java.util.Optional;
import java.util.Set;

/**
 * Validates post-login redirect targets so only safe, application-local
 * destinations are permitted (preventing open redirects and header injection).
 */
public final class RedirectUtil {

    private static final Set<String> SAFE_LOCAL_PATHS = Set.of(
            "/",
            "/home",
            "/index",
            "/index.jsp",
            "/forums",
            "/forum",
            "/threads",
            "/thread",
            "/threads/new",
            "/journals",
            "/journal",
            "/journals/new",
            "/members",
            "/member-list",
            "/profile",
            "/user",
            "/profile/edit",
            "/hello"
    );

    private RedirectUtil() {}

    /**
     * Validates and normalizes a redirect parameter into a safe context-relative path
     * (with optional query string), or returns {@link Optional#empty()} if unsafe.
     */
    public static Optional<String> resolveSafeRedirect(String rawRedirect) {
        if (rawRedirect == null) {
            return Optional.empty();
        }

        String candidate = rawRedirect.trim();
        if (candidate.isEmpty() || !candidate.startsWith("/")) {
            return Optional.empty();
        }

        // Reject protocol-relative URLs (//evil.com), backslash tricks (/\evil.com), control chars, or spaces
        if (candidate.length() > 1 && (candidate.charAt(1) == '/' || candidate.charAt(1) == '\\')) {
            return Optional.empty();
        }

        for (int i = 0; i < candidate.length(); i++) {
            char ch = candidate.charAt(i);
            if (ch == '\\' || ch < 0x20 || ch == 0x7F || Character.isWhitespace(ch)) {
                return Optional.empty();
            }
        }

        final URI uri;
        try {
            uri = URI.create(candidate);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }

        if (uri.isAbsolute()
                || uri.getScheme() != null
                || uri.getAuthority() != null
                || uri.getRawAuthority() != null
                || uri.getHost() != null
                || uri.getUserInfo() != null) {
            return Optional.empty();
        }

        URI normalized = uri.normalize();
        String path = normalized.getPath();
        if (path == null || !path.startsWith("/") || path.startsWith("//") || path.contains("..")) {
            return Optional.empty();
        }

        if (!SAFE_LOCAL_PATHS.contains(path)) {
            return Optional.empty();
        }

        String query = uri.getRawQuery();
        String safeTarget = (query != null && !query.isEmpty()) ? (path + "?" + query) : path;
        return Optional.of(safeTarget);
    }

    /**
     * Builds the full safe redirect URL including context path, falling back to "/".
     */
    public static String buildSafeRedirectUrl(HttpServletRequest request, String rawRedirect) {
        String safeRelative = resolveSafeRedirect(rawRedirect).orElse("/");
        return request.getContextPath() + safeRelative;
    }
}
