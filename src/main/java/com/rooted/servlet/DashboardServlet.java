package com.rooted.servlet;

import com.rooted.dao.ForumThreadDAO;
import com.rooted.dao.JournalDAO;
import com.rooted.dao.ProjectDAO;
import com.rooted.dao.TipDAO;
import com.rooted.dao.UserDAO;
import com.rooted.model.ForumThread;
import com.rooted.model.Journal;
import com.rooted.model.Project;
import com.rooted.model.Tip;
import com.rooted.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Unified Gardener Dashboard aggregating Tip Sharing, Ongoing Discussions,
 * Personal Gardening Projects, and Profile Management.
 * Protected by AuthFilter.
 */
@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();
    private final TipDAO tipDAO = new TipDAO();
    private final ProjectDAO projectDAO = new ProjectDAO();
    private final ForumThreadDAO threadDAO = new ForumThreadDAO();
    private final JournalDAO journalDAO = new JournalDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        int userId = (Integer) session.getAttribute("userId");

        try {
            Optional<User> userOpt = userDAO.findById(userId);
            if (userOpt.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/logout");
                return;
            }

            List<Tip> myTips = tipDAO.findByUserId(userId);
            List<Project> myProjects = projectDAO.findByUserId(userId);
            List<ForumThread> myThreads = threadDAO.findByUserId(userId);
            List<ForumThread> recentDiscussions = threadDAO.findRecent(6);
            List<Journal> myJournals = journalDAO.findByUserId(userId);

            request.setAttribute("user", userOpt.get());
            request.setAttribute("myTips", myTips);
            request.setAttribute("myProjects", myProjects);
            request.setAttribute("myThreads", myThreads);
            request.setAttribute("recentDiscussions", recentDiscussions);
            request.setAttribute("myJournals", myJournals);

            request.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(request, response);

        } catch (SQLException e) {
            getServletContext().log("Database error loading Gardener Dashboard", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to load your dashboard.");
        }
    }
}
