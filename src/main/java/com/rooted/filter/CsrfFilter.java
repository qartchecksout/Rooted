package com.rooted.filter;

import com.rooted.util.CsrfUtil;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Set;

/**
 * Filter that ensures active sessions carry a CSRF token and validates CSRF tokens
 * on state-changing POST requests for threads, replies, journals, and user profiles.
 */
public class CsrfFilter implements Filter {

    private static final Set<String> PROTECTED_POST_PATHS = Set.of(
            "/threads/new",
            "/reply",
            "/journals/new",
            "/profile/edit",
            "/tips/new",
            "/tips/edit",
            "/tips/delete",
            "/projects/new",
            "/projects/edit",
            "/projects/delete",
            "/admin/users/create",
            "/admin/users/edit",
            "/admin/users/delete",
            "/admin/moderate",
            "/admin/settings"
    );

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        HttpSession session = request.getSession(false);
        if (session != null) {
            CsrfUtil.getOrCreateToken(session);
        }

        String relativePath = extractRelativePath(request);
        if ("POST".equalsIgnoreCase(request.getMethod()) && PROTECTED_POST_PATHS.contains(relativePath)) {
            if (!CsrfUtil.isValid(request)) {
                response.sendError(
                        HttpServletResponse.SC_FORBIDDEN,
                        "Invalid or missing CSRF token. Please refresh the page and try again."
                );
                return;
            }
        }

        chain.doFilter(req, res);
    }

    private String extractRelativePath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }
}
