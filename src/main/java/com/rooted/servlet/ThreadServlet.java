package com.rooted.servlet;

import com.rooted.exception.DataAccessException;
import com.rooted.model.Forum;
import com.rooted.model.ForumThread;
import com.rooted.model.Post;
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
 * Controller for displaying an individual discussion thread and its replies.
 */
@WebServlet({"/threads", "/thread"})
public class ThreadServlet extends AbstractBaseServlet {

    private final ForumService forumService;

    public ThreadServlet() {
        this(new ForumServiceImpl());
    }

    public ThreadServlet(ForumService forumService) {
        this.forumService = forumService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String idParam = request.getParameter("id");
        if (idParam == null || idParam.isEmpty()) {
            redirectTo(request, response, "/forums");
            return;
        }

        try {
            int threadId = Integer.parseInt(idParam);
            Optional<ForumThread> threadOpt = forumService.getThreadById(threadId);

            if (threadOpt.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Discussion thread not found.");
                return;
            }

            ForumThread thread = threadOpt.get();
            List<Post> posts = forumService.getPostsByThreadId(thread.getId());
            Optional<Forum> forumOpt = forumService.getForumById(thread.getForumId());

            request.setAttribute("thread", thread);
            request.setAttribute("posts", posts);
            forumOpt.ifPresent(forum -> request.setAttribute("forum", forum));

            request.getRequestDispatcher("/WEB-INF/views/thread.jsp").forward(request, response);

        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid thread ID.");
        } catch (DataAccessException e) {
            getServletContext().log("Database error in ThreadServlet", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to load thread details.");
        }
    }
}
