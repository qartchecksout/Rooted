package com.rooted.servlet;

import com.rooted.dao.ActivityLogDAO;
import com.rooted.dao.SettingDAO;
import com.rooted.dao.TipDAO;
import com.rooted.dao.UserDAO;
import com.rooted.model.User;
import com.rooted.util.PasswordUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Handles administrative actions:
 * - User Management (create, edit, delete)
 * - Content Moderation (approve / reject / delete tips)
 * - System Settings updates
 * Protected by AdminFilter.
 */
@WebServlet(urlPatterns = {
    "/admin/users/create",
    "/admin/users/edit",
    "/admin/users/delete",
    "/admin/moderate",
    "/admin/settings"
})
public class AdminActionServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();
    private final TipDAO tipDAO = new TipDAO();
    private final SettingDAO settingDAO = new SettingDAO();
    private final ActivityLogDAO logDAO = new ActivityLogDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if ("/admin/users/edit".equals(request.getServletPath())) {
            String idParam = request.getParameter("id");
            try {
                int targetId = Integer.parseInt(idParam);
                Optional<User> userOpt = userDAO.findById(targetId);
                if (userOpt.isEmpty()) {
                    response.sendRedirect(request.getContextPath() + "/admin?error=User+not+found#users");
                    return;
                }
                request.setAttribute("editUser", userOpt.get());
                request.getRequestDispatcher("/WEB-INF/views/admin/edit_user.jsp").forward(request, response);
                return;
            } catch (Exception e) {
                response.sendRedirect(request.getContextPath() + "/admin#users");
                return;
            }
        }

        response.sendRedirect(request.getContextPath() + "/admin");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        int adminId = (Integer) session.getAttribute("userId");
        String adminName = (String) session.getAttribute("username");
        String path = request.getServletPath();

        try {
            switch (path) {
                case "/admin/users/create":
                    handleCreateUser(request, response, adminId, adminName);
                    break;
                case "/admin/users/edit":
                    handleEditUser(request, response, adminId, adminName);
                    break;
                case "/admin/users/delete":
                    handleDeleteUser(request, response, adminId, adminName);
                    break;
                case "/admin/moderate":
                    handleModerateTip(request, response, adminId, adminName);
                    break;
                case "/admin/settings":
                    handleUpdateSettings(request, response, adminId, adminName);
                    break;
                default:
                    response.sendRedirect(request.getContextPath() + "/admin");
            }
        } catch (SQLException e) {
            getServletContext().log("Admin action database error", e);
            response.sendRedirect(request.getContextPath() + "/admin?error=Database+error+occurred");
        }
    }

    private void handleCreateUser(HttpServletRequest request, HttpServletResponse response,
                                  int adminId, String adminName) throws SQLException, IOException {
        String username = trimOrEmpty(request.getParameter("username"));
        String email = trimOrEmpty(request.getParameter("email"));
        String password = request.getParameter("password");
        String role = "ADMIN".equalsIgnoreCase(request.getParameter("role")) ? "ADMIN" : "GARDENER";
        String bio = trimOrEmpty(request.getParameter("bio"));

        if (username.length() < 3 || email.isEmpty() || password == null || password.length() < 6) {
            response.sendRedirect(request.getContextPath()
                    + "/admin?error=Username+(min+3),+valid+email,+and+password+(min+6)+are+required#users");
            return;
        }
        if (userDAO.findByUsername(username).isPresent() || userDAO.findByEmail(email).isPresent()) {
            response.sendRedirect(request.getContextPath()
                    + "/admin?error=Username+or+email+already+exists#users");
            return;
        }

        User user = new User(username, email, PasswordUtil.hashPassword(password));
        user.setRole(role);
        user.setBio(bio.isEmpty() ? null : bio);
        userDAO.save(user);

        logDAO.log(adminId, adminName, "ADMIN_USER_CREATED",
                "Created user '" + username + "' with role " + role + ".");
        response.sendRedirect(request.getContextPath() + "/admin?userCreated=true#users");
    }

    private void handleEditUser(HttpServletRequest request, HttpServletResponse response,
                                int adminId, String adminName) throws SQLException, IOException, ServletException {
        int targetId = Integer.parseInt(request.getParameter("id"));
        String username = trimOrEmpty(request.getParameter("username"));
        String email = trimOrEmpty(request.getParameter("email"));
        String role = "ADMIN".equalsIgnoreCase(request.getParameter("role")) ? "ADMIN" : "GARDENER";
        String bio = trimOrEmpty(request.getParameter("bio"));

        if (username.length() < 3 || email.isEmpty()) {
            Optional<User> u = userDAO.findById(targetId);
            u.ifPresent(val -> request.setAttribute("editUser", val));
            request.setAttribute("error", "Username and email cannot be empty.");
            request.getRequestDispatcher("/WEB-INF/views/admin/edit_user.jsp").forward(request, response);
            return;
        }

        userDAO.updateUserByAdmin(targetId, username, email, role, bio);

        // Keep own session in sync if admin edited themselves
        if (targetId == adminId) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.setAttribute("username", username);
                session.setAttribute("email", email);
                session.setAttribute("role", role);
            }
        }

        logDAO.log(adminId, adminName, "ADMIN_USER_UPDATED",
                "Updated user #" + targetId + " ('" + username + "', role: " + role + ").");
        response.sendRedirect(request.getContextPath() + "/admin?userUpdated=true#users");
    }

    private void handleDeleteUser(HttpServletRequest request, HttpServletResponse response,
                                  int adminId, String adminName) throws SQLException, IOException {
        int targetId = Integer.parseInt(request.getParameter("id"));
        if (targetId == adminId) {
            response.sendRedirect(request.getContextPath()
                    + "/admin?error=You+cannot+delete+your+own+admin+account#users");
            return;
        }

        Optional<User> targetOpt = userDAO.findById(targetId);
        userDAO.delete(targetId);
        String deletedName = targetOpt.map(User::getUsername).orElse("#" + targetId);
        logDAO.log(adminId, adminName, "ADMIN_USER_DELETED", "Deleted user account '" + deletedName + "'.");
        response.sendRedirect(request.getContextPath() + "/admin?userDeleted=true#users");
    }

    private void handleModerateTip(HttpServletRequest request, HttpServletResponse response,
                                   int adminId, String adminName) throws SQLException, IOException {
        int tipId = Integer.parseInt(request.getParameter("tipId"));
        String decision = request.getParameter("decision");

        if ("DELETE".equalsIgnoreCase(decision)) {
            tipDAO.delete(tipId);
            logDAO.log(adminId, adminName, "ADMIN_TIP_DELETED", "Removed tip #" + tipId + ".");
        } else {
            String newStatus = "APPROVE".equalsIgnoreCase(decision) ? "APPROVED" : "REJECTED";
            tipDAO.updateStatus(tipId, newStatus);
            logDAO.log(adminId, adminName, "ADMIN_TIP_MODERATED",
                    "Marked tip #" + tipId + " as " + newStatus + ".");
        }
        response.sendRedirect(request.getContextPath() + "/admin?moderated=true#moderation");
    }

    private void handleUpdateSettings(HttpServletRequest request, HttpServletResponse response,
                                      int adminId, String adminName) throws SQLException, IOException {
        String siteTitle = trimOrEmpty(request.getParameter("site_title"));
        String registrationOpen = "true".equalsIgnoreCase(request.getParameter("registration_open")) ? "true" : "false";
        String requireTipApproval = "true".equalsIgnoreCase(request.getParameter("require_tip_approval")) ? "true" : "false";
        String communityNotice = trimOrEmpty(request.getParameter("community_notice"));

        if (siteTitle.isEmpty()) {
            siteTitle = "Rooted — A Gardening Community";
        }

        settingDAO.saveOrUpdate("site_title", siteTitle);
        settingDAO.saveOrUpdate("registration_open", registrationOpen);
        settingDAO.saveOrUpdate("require_tip_approval", requireTipApproval);
        settingDAO.saveOrUpdate("community_notice", communityNotice);

        // Refresh global ServletContext attributes immediately
        getServletContext().setAttribute("siteTitle", siteTitle);
        getServletContext().setAttribute("communityNotice", communityNotice);

        logDAO.log(adminId, adminName, "ADMIN_SETTINGS_UPDATED",
                "Updated system settings (registration_open=" + registrationOpen
                + ", require_tip_approval=" + requireTipApproval + ").");
        response.sendRedirect(request.getContextPath() + "/admin?settingsSaved=true#settings");
    }

    private String trimOrEmpty(String s) {
        return s != null ? s.trim() : "";
    }
}
