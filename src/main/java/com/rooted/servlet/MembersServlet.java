package com.rooted.servlet;

import com.rooted.exception.DataAccessException;
import com.rooted.model.User;
import com.rooted.service.ProfileService;
import com.rooted.service.ProfileServiceImpl;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Controller for browsing the community members directory.
 */
@WebServlet({"/members", "/member-list"})
public class MembersServlet extends AbstractBaseServlet {

    private final ProfileService profileService;

    public MembersServlet() {
        this(new ProfileServiceImpl());
    }

    public MembersServlet(ProfileService profileService) {
        this.profileService = profileService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            List<User> members = profileService.getAllMembers();
            request.setAttribute("members", members);
            request.getRequestDispatcher("/WEB-INF/views/members.jsp").forward(request, response);

        } catch (DataAccessException e) {
            getServletContext().log("Database error loading member list", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to load community members.");
        }
    }
}
