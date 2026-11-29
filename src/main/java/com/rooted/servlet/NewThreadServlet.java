package com.rooted.servlet;

import com.rooted.dao.ActivityLogDAO;
import com.rooted.exception.DataAccessException;
import com.rooted.exception.ResourceNotFoundException;
import com.rooted.exception.ValidationException;
import com.rooted.model.Forum;
import com.rooted.model.ForumThread;
import com.rooted.service.ForumService;
import com.rooted.service.ForumServiceImpl;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

/**
 * Controller for creating a new discussion thread.
 * Protected by AuthFilter and CsrfFilter.
 */
@WebServlet("/threads/new")
public class NewThreadServlet extends AbstractBaseServlet {

    private static final String NEW_THREAD_VIEW = "/WEB-INF/views/new_thread.jsp";

    private final ForumService forumService;
    private final ActivityLogDAO logDAO = new ActivityLogDAO();

    public NewThreadServlet() {
        this(new ForumServiceImpl());
    }

    public NewThreadServlet(ForumService forumService) {
        this.forumService = forumService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            List<Forum> forums = forumService.getAllForums();
            request.setAttribute("forums", forums);

            String forumIdParam = request.getParameter("forumId");
            if (forumIdParam != null && !forumIdParam.isEmpty()) {
                request.setAttribute("selectedForumId", forumIdParam);
            }

            request.getRequestDispatcher(NEW_THREAD_VIEW).forward(request, response);

        } catch (DataAccessException e) {
            getServletContext().log("Failed to load forums for new thread form", e);
            redirectTo(request, response, "/forums");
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

        String forumIdStr = trimParam(request, "forumId");
        String title = trimParam(request, "title");
        String body = trimParam(request, "body");

        request.setAttribute("title", title);
        request.setAttribute("body", body);
        request.setAttribute("selectedForumId", forumIdStr);

        try {
            List<Forum> forums = forumService.getAllForums();
            request.setAttribute("forums", forums);

            if (forumIdStr.isEmpty()) {
                forwardWithError(request, response, NEW_THREAD_VIEW, "Please select a discussion board.");
                return;
            }

            int forumId = Integer.parseInt(forumIdStr);
            ForumThread thread = forumService.createThreadWithInitialPost(forumId, userId, title, body);

            HttpSession session = request.getSession(false);
            String username = session != null ? (String) session.getAttribute("username") : "member";
            logDAO.log(userId, username, "THREAD_CREATED", "Started discussion '" + title + "'.");

            redirectTo(request, response, "/threads?id=" + thread.getId() + "&posted=true");

        } catch (NumberFormatException e) {
            forwardWithError(request, response, NEW_THREAD_VIEW, "Invalid discussion board selected.");
        } catch (ValidationException | ResourceNotFoundException e) {
            forwardWithError(request, response, NEW_THREAD_VIEW, e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error creating thread", e);
            forwardWithError(request, response, NEW_THREAD_VIEW,
                    "Database error occurred while saving your discussion.");
        }
    }
}
