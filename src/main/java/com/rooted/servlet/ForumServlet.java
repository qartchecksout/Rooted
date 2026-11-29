package com.rooted.servlet;

import com.rooted.exception.DataAccessException;
import com.rooted.model.Forum;
import com.rooted.model.ForumThread;
import com.rooted.service.ForumService;
import com.rooted.service.ForumServiceImpl;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Controller for forum boards.
 * Displays either all discussion boards + recent threads (/forums) or
 * all discussion threads within a specific forum (/forums?id=1).
 */
@WebServlet({"/forums", "/forum"})
public class ForumServlet extends AbstractBaseServlet {

    private final ForumService forumService;

    public ForumServlet() {
        this(new ForumServiceImpl());
    }

    public ForumServlet(ForumService forumService) {
        this.forumService = forumService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String idParam = request.getParameter("id");
        String slugParam = request.getParameter("slug");

        if ((idParam == null || idParam.isEmpty()) && (slugParam == null || slugParam.isEmpty())) {
            try {
                List<Forum> forums = forumService.getAllForums();
                List<ForumThread> recentThreads = forumService.getRecentThreads(15);
                request.setAttribute("forums", forums);
                request.setAttribute("recentThreads", recentThreads);
                request.getRequestDispatcher("/WEB-INF/views/forums.jsp").forward(request, response);
                return;
            } catch (DataAccessException e) {
                getServletContext().log("Failed to load forums", e);
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to load discussion boards.");
                return;
            }
        }

        try {
            Optional<Forum> forumOpt = Optional.empty();

            if (idParam != null && !idParam.isEmpty()) {
                try {
                    int forumId = Integer.parseInt(idParam);
                    forumOpt = forumService.getForumById(forumId);
                } catch (NumberFormatException ignored) {
                }
            } else if (slugParam != null && !slugParam.isEmpty()) {
                forumOpt = forumService.getForumBySlug(slugParam);
            }

            if (forumOpt.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "The requested forum board does not exist.");
                return;
            }

            Forum forum = forumOpt.get();
            List<ForumThread> threads = forumService.getThreadsByForumId(forum.getId());

            request.setAttribute("forum", forum);
            request.setAttribute("threads", threads);

            request.getRequestDispatcher("/WEB-INF/views/forum.jsp").forward(request, response);

        } catch (DataAccessException e) {
            getServletContext().log("Database error in ForumServlet", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to load forum threads.");
        }
    }
}
