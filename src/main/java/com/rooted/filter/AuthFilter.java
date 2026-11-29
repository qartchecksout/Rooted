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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Filter that protects routes requiring an authenticated member session.
 * If not logged in, redirects to /login with the intended redirect URL.
 */
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        HttpSession session = request.getSession(false);
        boolean isLoggedIn = (session != null && session.getAttribute("userId") != null);

        if (isLoggedIn) {
            CsrfUtil.getOrCreateToken(session);
            // Prevent browser caching of authenticated pages/forms after logout
            response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
            response.setHeader("Pragma", "no-cache");
            response.setDateHeader("Expires", 0);
            chain.doFilter(req, res);
        } else {
            String uri = request.getRequestURI();
            String contextPath = request.getContextPath();
            String relative = uri.substring(contextPath.length());

            if ("/reply".equals(relative)) {
                response.sendRedirect(contextPath + "/login");
                return;
            }

            String query = request.getQueryString();
            if (query != null && !query.isEmpty()) {
                relative += "?" + query;
            }

            String target = URLEncoder.encode(relative, StandardCharsets.UTF_8);
            response.sendRedirect(contextPath + "/login?redirect=" + target);
        }
    }
}
