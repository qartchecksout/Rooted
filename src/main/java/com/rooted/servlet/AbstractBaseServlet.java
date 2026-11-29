package com.rooted.servlet;

import com.rooted.model.User;
import com.rooted.util.CsrfUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Abstract base servlet providing shared session, authentication, CSRF,
 * and view-forwarding helpers for Rooted HTTP controllers.
 */
public abstract class AbstractBaseServlet extends HttpServlet {

    protected static final int SESSION_TIMEOUT_SECONDS = 30 * 60;

    protected Integer getAuthenticatedUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object attr = session.getAttribute("userId");
        return (attr instanceof Integer id) ? id : null;
    }

    /**
     * Replaces any prior session to prevent session fixation, sets an explicit
     * inactivity timeout, binds member identity attributes, and rotates the CSRF token.
     */
    protected HttpSession establishAuthenticatedSession(HttpServletRequest request, User user) {
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }

        HttpSession session = request.getSession(true);
        session.setMaxInactiveInterval(SESSION_TIMEOUT_SECONDS);
        session.setAttribute("userId", user.getId());
        session.setAttribute("username", user.getUsername());
        session.setAttribute("email", user.getEmail());
        session.setAttribute("role", user.getRole() != null ? user.getRole() : "GARDENER");
        CsrfUtil.rotateToken(session);
        return session;
    }

    protected String trimParam(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return (value != null) ? value.trim() : "";
    }

    protected void forwardWithError(HttpServletRequest request, HttpServletResponse response,
                                    String viewPath, String errorMessage)
            throws ServletException, IOException {
        request.setAttribute("error", errorMessage);
        request.getRequestDispatcher(viewPath).forward(request, response);
    }

    protected void redirectTo(HttpServletRequest request, HttpServletResponse response, String relativePath)
            throws IOException {
        response.sendRedirect(request.getContextPath() + relativePath);
    }
}
