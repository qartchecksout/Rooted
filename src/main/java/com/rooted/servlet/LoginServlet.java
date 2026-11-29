package com.rooted.servlet;

import com.rooted.exception.AuthenticationException;
import com.rooted.exception.DataAccessException;
import com.rooted.exception.ValidationException;
import com.rooted.model.User;
import com.rooted.service.AuthService;
import com.rooted.service.AuthServiceImpl;
import com.rooted.util.RedirectUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Optional;

/**
 * Handles member authentication.
 * GET: Displays login form.
 * POST: Verifies credentials, initializes session, and redirects to safe local destination or home.
 */
@WebServlet("/login")
public class LoginServlet extends AbstractBaseServlet {

    private static final String LOGIN_VIEW = "/WEB-INF/views/login.jsp";

    private final AuthService authService;

    public LoginServlet() {
        this(new AuthServiceImpl());
    }

    public LoginServlet(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (getAuthenticatedUserId(request) != null) {
            redirectTo(request, response, "/");
            return;
        }

        // Only carry forward validated, application-local redirect targets
        Optional<String> safeRedirect = RedirectUtil.resolveSafeRedirect(request.getParameter("redirect"));
        safeRedirect.ifPresent(target -> request.setAttribute("redirect", target));

        request.getRequestDispatcher(LOGIN_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String usernameOrEmail = trimParam(request, "usernameOrEmail");
        String password = request.getParameter("password");
        String rawRedirect = request.getParameter("redirect");

        request.setAttribute("usernameOrEmail", usernameOrEmail);
        RedirectUtil.resolveSafeRedirect(rawRedirect)
                .ifPresent(target -> request.setAttribute("redirect", target));

        try {
            User user = authService.authenticate(usernameOrEmail, password);
            establishAuthenticatedSession(request, user);

            String destination = RedirectUtil.buildSafeRedirectUrl(request, rawRedirect);
            response.sendRedirect(destination);

        } catch (ValidationException | AuthenticationException e) {
            forwardWithError(request, response, LOGIN_VIEW, e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error during login", e);
            forwardWithError(request, response, LOGIN_VIEW,
                    "A database error occurred. Please verify database connectivity.");
        }
    }
}
