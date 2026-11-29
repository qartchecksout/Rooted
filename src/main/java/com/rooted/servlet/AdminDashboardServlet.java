package com.rooted.servlet;

import com.rooted.dao.ActivityLogDAO;
import com.rooted.dao.ForumThreadDAO;
import com.rooted.dao.ProjectDAO;
import com.rooted.dao.SettingDAO;
import com.rooted.dao.TipDAO;
import com.rooted.dao.UserDAO;
import com.rooted.model.ActivityLog;
import com.rooted.model.Tip;
import com.rooted.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Controller for the Admin Dashboard (/admin).
 * Provides User Management, Content Moderation, System Settings, and Activity Monitoring.
 * Protected by AdminFilter.
 */
@WebServlet("/admin")
public class AdminDashboardServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();
    private final TipDAO tipDAO = new TipDAO();
    private final SettingDAO settingDAO = new SettingDAO();
    private final ActivityLogDAO logDAO = new ActivityLogDAO();
    private final ProjectDAO projectDAO = new ProjectDAO();
    private final ForumThreadDAO threadDAO = new ForumThreadDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            List<User> users = userDAO.findAll();
            List<Tip> pendingTips = tipDAO.findByStatus("PENDING");
            List<Tip> allTips = tipDAO.findAll();
            Map<String, String> settings = settingDAO.findAllAsMap();
            List<ActivityLog> recentLogs = logDAO.findRecent(30);
            int projectCount = projectDAO.countAll();
            int threadCount = threadDAO.findRecent(1000).size();

            request.setAttribute("users", users);
            request.setAttribute("pendingTips", pendingTips);
            request.setAttribute("allTips", allTips);
            request.setAttribute("settings", settings);
            request.setAttribute("recentLogs", recentLogs);
            request.setAttribute("projectCount", projectCount);
            request.setAttribute("threadCount", threadCount);

            request.getRequestDispatcher("/WEB-INF/views/admin/admin_dashboard.jsp").forward(request, response);

        } catch (SQLException e) {
            getServletContext().log("Database error loading Admin Dashboard", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to load Admin Dashboard.");
        }
    }
}
