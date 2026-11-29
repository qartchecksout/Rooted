package com.rooted.servlet;

import com.rooted.exception.DataAccessException;
import com.rooted.exception.ValidationException;
import com.rooted.model.User;
import com.rooted.service.AuthService;
import com.rooted.service.AuthServiceImpl;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Handles member registration.
 * GET: Displays registration form.
 * POST: Validates input, hashes password, saves user via AuthService, and starts a session.
 */
@WebServlet("/register")
public class RegisterServlet extends AbstractBaseServlet {

    private static final String REGISTER_VIEW = "/WEB-INF/views/register.jsp";

    private final AuthService authService;

    public RegisterServlet() {
        this(new AuthServiceImpl());
    }

    public RegisterServlet(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (getAuthenticatedUserId(request) != null) {
            redirectTo(request, response, "/");
            return;
        }

        request.getRequestDispatcher(REGISTER_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String username = trimParam(request, "username");
        String email = trimParam(request, "email");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");
        String bio = trimParam(request, "bio");

        request.setAttribute("username", username);
        request.setAttribute("email", email);
        request.setAttribute("bio", bio);

        try {
            User newUser = authService.register(username, email, password, confirmPassword, bio);
            establishAuthenticatedSession(request, newUser);
            redirectTo(request, response, "/");

        } catch (ValidationException e) {
            forwardWithError(request, response, REGISTER_VIEW, e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error during registration", e);
            forwardWithError(request, response, REGISTER_VIEW,
                    "A database error occurred. Please make sure the database is running and try again.");
        }
    }
}
