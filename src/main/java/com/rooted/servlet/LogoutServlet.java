package com.rooted.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Handles member logout by invalidating the server session, expiring the
 * session cookie, and disabling client caching before redirecting to login.
 */
@WebServlet("/logout")
public class LogoutServlet extends AbstractBaseServlet {

    private static final String SESSION_COOKIE_NAME = "ROOTED_JSESSIONID";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processLogout(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processLogout(request, response);
    }

    private void processLogout(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        // Instruct browser to discard the session cookie immediately
        String contextPath = request.getContextPath();
        Cookie expiredCookie = new Cookie(SESSION_COOKIE_NAME, "");
        expiredCookie.setPath((contextPath == null || contextPath.isEmpty()) ? "/" : contextPath);
        expiredCookie.setMaxAge(0);
        expiredCookie.setHttpOnly(true);
        expiredCookie.setSecure(true);
        expiredCookie.setAttribute("SameSite", "Lax");
        response.addCookie(expiredCookie);

        // Prevent back-button access to previously cached authenticated pages
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        redirectTo(request, response, "/login?loggedOut=true");
    }
}
