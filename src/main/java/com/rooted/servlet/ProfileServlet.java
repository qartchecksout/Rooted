package com.rooted.servlet;

import com.rooted.exception.DataAccessException;
import com.rooted.model.ForumThread;
import com.rooted.model.Journal;
import com.rooted.model.User;
import com.rooted.service.ProfileService;
import com.rooted.service.ProfileServiceImpl;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Controller for viewing a member's public profile, garden journals, and forum topics.
 */
@WebServlet({"/profile", "/user"})
public class ProfileServlet extends AbstractBaseServlet {

    private final ProfileService profileService;

    public ProfileServlet() {
        this(new ProfileServiceImpl());
    }

    public ProfileServlet(ProfileService profileService) {
        this.profileService = profileService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String idParam = request.getParameter("id");
        int targetUserId;

        if (idParam != null && !idParam.isEmpty()) {
            try {
                targetUserId = Integer.parseInt(idParam);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid member ID.");
                return;
            }
        } else {
            Integer currentUserId = getAuthenticatedUserId(request);
            if (currentUserId != null) {
                targetUserId = currentUserId;
            } else {
                redirectTo(request, response, "/members");
                return;
            }
        }

        try {
            Optional<User> userOpt = profileService.findById(targetUserId);
            if (userOpt.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Member not found.");
                return;
            }

            User profileUser = userOpt.get();
            List<ForumThread> userThreads = profileService.getMemberThreads(profileUser.getId());
            List<Journal> userJournals = profileService.getMemberJournals(profileUser.getId());

            Integer currentUserId = getAuthenticatedUserId(request);
            boolean isOwnProfile = (currentUserId != null && currentUserId == profileUser.getId());

            request.setAttribute("profileUser", profileUser);
            request.setAttribute("userThreads", userThreads);
            request.setAttribute("userJournals", userJournals);
            request.setAttribute("isOwnProfile", isOwnProfile);

            request.getRequestDispatcher("/WEB-INF/views/profile.jsp").forward(request, response);

        } catch (DataAccessException e) {
            getServletContext().log("Database error in ProfileServlet", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to load member profile.");
        }
    }
}
