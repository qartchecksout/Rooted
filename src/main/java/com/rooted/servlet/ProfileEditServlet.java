package com.rooted.servlet;

import com.rooted.dao.ActivityLogDAO;
import com.rooted.exception.DataAccessException;
import com.rooted.exception.ResourceNotFoundException;
import com.rooted.exception.ValidationException;
import com.rooted.model.User;
import com.rooted.service.ProfileService;
import com.rooted.service.ProfileServiceImpl;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Optional;

/**
 * Controller for allowing a member to edit their personal bio and gardening preferences.
 * Protected by AuthFilter and CsrfFilter.
 */
@WebServlet("/profile/edit")
public class ProfileEditServlet extends AbstractBaseServlet {

    private static final String EDIT_PROFILE_VIEW = "/WEB-INF/views/edit_profile.jsp";

    private final ProfileService profileService;
    private final ActivityLogDAO logDAO = new ActivityLogDAO();

    public ProfileEditServlet() {
        this(new ProfileServiceImpl());
    }

    public ProfileEditServlet(ProfileService profileService) {
        this.profileService = profileService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Integer userId = getAuthenticatedUserId(request);
        if (userId == null) {
            redirectTo(request, response, "/login");
            return;
        }

        try {
            Optional<User> userOpt = profileService.findById(userId);
            if (userOpt.isEmpty()) {
                redirectTo(request, response, "/home");
                return;
            }

            request.setAttribute("user", userOpt.get());
            request.getRequestDispatcher(EDIT_PROFILE_VIEW).forward(request, response);

        } catch (DataAccessException e) {
            getServletContext().log("Failed to load user for profile edit", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error loading profile.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Integer userId = getAuthenticatedUserId(request);
        if (userId == null) {
            redirectTo(request, response, "/login");
            return;
        }

        String bio = trimParam(request, "bio");
        String preferences = trimParam(request, "preferences");

        try {
            profileService.updateProfile(userId, bio, preferences);

            HttpSession session = request.getSession(false);
            String username = session != null ? (String) session.getAttribute("username") : "member";
            logDAO.log(userId, username, "PROFILE_UPDATED", "Updated garden profile bio and preferences.");

            redirectTo(request, response, "/profile?id=" + userId + "&updated=true");

        } catch (ValidationException | ResourceNotFoundException | DataAccessException e) {
            getServletContext().log("Failed to update user profile", e);
            try {
                profileService.findById(userId).ifPresent(user -> {
                    user.setBio(bio);
                    user.setPreferences(preferences);
                    request.setAttribute("user", user);
                });
            } catch (DataAccessException ignored) {
            }
            forwardWithError(request, response, EDIT_PROFILE_VIEW, "Failed to update profile. Please try again.");
        }
    }
}
