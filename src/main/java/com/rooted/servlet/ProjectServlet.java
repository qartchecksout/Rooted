package com.rooted.servlet;

import com.rooted.dao.ActivityLogDAO;
import com.rooted.dao.ProjectDAO;
import com.rooted.model.Project;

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
 * Controller for managing a gardener's personal gardening projects and progress updates.
 * Protected by AuthFilter.
 */
@WebServlet(urlPatterns = {"/projects", "/projects/new", "/projects/edit", "/projects/delete"})
public class ProjectServlet extends HttpServlet {

    private final ProjectDAO projectDAO = new ProjectDAO();
    private final ActivityLogDAO logDAO = new ActivityLogDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        int userId = (Integer) session.getAttribute("userId");
        String path = request.getServletPath();

        if ("/projects/new".equals(path)) {
            request.getRequestDispatcher("/WEB-INF/views/new_project.jsp").forward(request, response);
            return;
        }

        if ("/projects/edit".equals(path)) {
            String idParam = request.getParameter("id");
            if (idParam == null || idParam.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/projects");
                return;
            }
            try {
                int projectId = Integer.parseInt(idParam);
                Optional<Project> projectOpt = projectDAO.findById(projectId);
                if (projectOpt.isEmpty() || projectOpt.get().getUserId() != userId) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "Gardening project not found.");
                    return;
                }
                request.setAttribute("project", projectOpt.get());
                request.getRequestDispatcher("/WEB-INF/views/edit_project.jsp").forward(request, response);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid project ID.");
            } catch (SQLException e) {
                getServletContext().log("Failed to load project for editing", e);
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error loading project.");
            }
            return;
        }

        // Default: /projects list for logged-in user
        try {
            List<Project> projects = projectDAO.findByUserId(userId);
            request.setAttribute("projects", projects);
            request.getRequestDispatcher("/WEB-INF/views/projects.jsp").forward(request, response);
        } catch (SQLException e) {
            getServletContext().log("Database error loading projects", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to load gardening projects.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        int userId = (Integer) session.getAttribute("userId");
        String username = (String) session.getAttribute("username");
        String path = request.getServletPath();

        if ("/projects/delete".equals(path)) {
            try {
                int projectId = Integer.parseInt(request.getParameter("id"));
                projectDAO.delete(projectId, userId);
                logDAO.log(userId, username, "PROJECT_DELETED", "Deleted gardening project #" + projectId + ".");
                response.sendRedirect(request.getContextPath() + "/projects?deleted=true");
            } catch (Exception e) {
                response.sendRedirect(request.getContextPath() + "/projects");
            }
            return;
        }

        String title = trimOrEmpty(request.getParameter("title"));
        String description = trimOrEmpty(request.getParameter("description"));
        String status = trimOrEmpty(request.getParameter("status"));
        int progress = parseProgress(request.getParameter("progressPercent"));

        if (status.isEmpty()) {
            status = (progress >= 100) ? "Completed" : (progress == 0 ? "Planning" : "In Progress");
        }
        if (progress >= 100) {
            status = "Completed";
        }

        if ("/projects/edit".equals(path)) {
            try {
                int projectId = Integer.parseInt(request.getParameter("id"));
                Optional<Project> existingOpt = projectDAO.findById(projectId);
                if (existingOpt.isEmpty() || existingOpt.get().getUserId() != userId) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "Project not found.");
                    return;
                }
                Project project = existingOpt.get();
                if (title.length() < 3 || description.length() < 5) {
                    request.setAttribute("project", project);
                    request.setAttribute("error", "Title (min 3 chars) and description (min 5 chars) are required.");
                    request.getRequestDispatcher("/WEB-INF/views/edit_project.jsp").forward(request, response);
                    return;
                }
                project.setTitle(title);
                project.setDescription(description);
                project.setProgressPercent(progress);
                project.setStatus(status);
                projectDAO.update(project);
                logDAO.log(userId, username, "PROJECT_UPDATED",
                        "Updated project '" + title + "' (" + progress + "% - " + status + ").");
                response.sendRedirect(request.getContextPath() + "/projects?updated=true");
            } catch (SQLException e) {
                getServletContext().log("Error updating project", e);
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to update project.");
            }
            return;
        }

        // /projects/new
        request.setAttribute("title", title);
        request.setAttribute("description", description);
        request.setAttribute("progressPercent", progress);
        request.setAttribute("status", status);

        if (title.length() < 3 || title.length() > 255) {
            request.setAttribute("error", "Project title must be between 3 and 255 characters.");
            request.getRequestDispatcher("/WEB-INF/views/new_project.jsp").forward(request, response);
            return;
        }
        if (description.length() < 5) {
            request.setAttribute("error", "Project description must be at least 5 characters.");
            request.getRequestDispatcher("/WEB-INF/views/new_project.jsp").forward(request, response);
            return;
        }

        try {
            Project project = new Project(userId, title, description, progress, status);
            projectDAO.save(project);
            logDAO.log(userId, username, "PROJECT_CREATED", "Started project '" + title + "'.");
            response.sendRedirect(request.getContextPath() + "/projects?created=true");
        } catch (SQLException e) {
            getServletContext().log("Failed to create project", e);
            request.setAttribute("error", "Database error creating gardening project.");
            request.getRequestDispatcher("/WEB-INF/views/new_project.jsp").forward(request, response);
        }
    }

    private int parseProgress(String raw) {
        try {
            int val = Integer.parseInt(raw);
            return Math.max(0, Math.min(100, val));
        } catch (Exception e) {
            return 0;
        }
    }

    private String trimOrEmpty(String s) {
        return s != null ? s.trim() : "";
    }
}
