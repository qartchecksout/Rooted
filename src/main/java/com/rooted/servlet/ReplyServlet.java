package com.rooted.servlet;

import com.rooted.dao.ActivityLogDAO;
import com.rooted.exception.DataAccessException;
import com.rooted.exception.ResourceNotFoundException;
import com.rooted.exception.ValidationException;
import com.rooted.service.ForumService;
import com.rooted.service.ForumServiceImpl;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Controller for posting a reply to an existing discussion thread.
 * Protected by AuthFilter and CsrfFilter.
 */
@WebServlet("/reply")
public class ReplyServlet extends AbstractBaseServlet {

    private final ForumService forumService;
    private final ActivityLogDAO logDAO = new ActivityLogDAO();

    public ReplyServlet() {
        this(new ForumServiceImpl());
    }

    public ReplyServlet(ForumService forumService) {
        this.forumService = forumService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        redirectTo(request, response, "/forums");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Integer userId = getAuthenticatedUserId(request);
        if (userId == null) {
            redirectTo(request, response, "/login");
            return;
        }

        String threadIdStr = trimParam(request, "threadId");
        String body = trimParam(request, "body");

        if (threadIdStr.isEmpty()) {
            redirectTo(request, response, "/forums");
            return;
        }

        try {
            int threadId = Integer.parseInt(threadIdStr);
            if (body.isEmpty()) {
                redirectTo(request, response, "/threads?id=" + threadId);
                return;
            }

            forumService.addReply(threadId, userId, body);

            HttpSession session = request.getSession(false);
            String username = session != null ? (String) session.getAttribute("username") : "member";
            logDAO.log(userId, username, "REPLY_POSTED", "Replied to discussion thread #" + threadId + ".");

            redirectTo(request, response, "/threads?id=" + threadId + "&replied=true");

        } catch (NumberFormatException | ValidationException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid thread ID or reply.");
        } catch (ResourceNotFoundException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Failed to save post reply", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error saving reply.");
        }
    }
}
