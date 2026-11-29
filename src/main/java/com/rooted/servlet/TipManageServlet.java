package com.rooted.servlet;

import com.rooted.dao.ActivityLogDAO;
import com.rooted.dao.SettingDAO;
import com.rooted.dao.TipDAO;
import com.rooted.model.Tip;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Handles creating, editing, and deleting shared gardening tips (including optional photo uploads).
 * Protected by AuthFilter.
 */
@WebServlet(urlPatterns = {"/tips/new", "/tips/edit", "/tips/delete"})
@MultipartConfig(
    fileSizeThreshold = 1024 * 512,       // 512 KB
    maxFileSize       = 1024 * 1024 * 5,  // 5 MB
    maxRequestSize    = 1024 * 1024 * 6   // 6 MB
)
public class TipManageServlet extends HttpServlet {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");

    private final TipDAO tipDAO = new TipDAO();
    private final SettingDAO settingDAO = new SettingDAO();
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
        String role = (String) session.getAttribute("role");
        String path = request.getServletPath();

        if ("/tips/new".equals(path)) {
            request.getRequestDispatcher("/WEB-INF/views/new_tip.jsp").forward(request, response);
            return;
        }

        if ("/tips/edit".equals(path)) {
            String idParam = request.getParameter("id");
            if (idParam == null || idParam.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/dashboard");
                return;
            }
            try {
                int tipId = Integer.parseInt(idParam);
                Optional<Tip> tipOpt = tipDAO.findById(tipId);
                if (tipOpt.isEmpty()) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "Tip not found.");
                    return;
                }
                Tip tip = tipOpt.get();
                if (tip.getUserId() != userId && !"ADMIN".equalsIgnoreCase(role)) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "You can only edit your own tips.");
                    return;
                }
                request.setAttribute("tip", tip);
                request.getRequestDispatcher("/WEB-INF/views/edit_tip.jsp").forward(request, response);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid tip ID.");
            } catch (SQLException e) {
                getServletContext().log("Failed to load tip for editing", e);
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error loading tip.");
            }
            return;
        }

        response.sendRedirect(request.getContextPath() + "/tips");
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
        String role = (String) session.getAttribute("role");
        String path = request.getServletPath();

        if ("/tips/delete".equals(path)) {
            handleDelete(request, response, userId, username, role);
            return;
        }

        if ("/tips/edit".equals(path)) {
            handleEdit(request, response, userId, username, role);
            return;
        }

        // /tips/new
        String title = trimOrEmpty(request.getParameter("title"));
        String description = trimOrEmpty(request.getParameter("description"));
        String photoUrlInput = trimOrEmpty(request.getParameter("photoUrl"));

        request.setAttribute("title", title);
        request.setAttribute("description", description);
        request.setAttribute("photoUrl", photoUrlInput);

        if (title.length() < 3 || title.length() > 255) {
            request.setAttribute("error", "Tip title must be between 3 and 255 characters.");
            request.getRequestDispatcher("/WEB-INF/views/new_tip.jsp").forward(request, response);
            return;
        }
        if (description.length() < 10) {
            request.setAttribute("error", "Tip description must be at least 10 characters.");
            request.getRequestDispatcher("/WEB-INF/views/new_tip.jsp").forward(request, response);
            return;
        }

        String finalPhotoUrl = null;
        try {
            String uploadedPath = saveUploadedPhoto(request);
            if (uploadedPath != null) {
                finalPhotoUrl = uploadedPath;
            } else if (!photoUrlInput.isEmpty()) {
                if (photoUrlInput.startsWith("http://") || photoUrlInput.startsWith("https://")) {
                    finalPhotoUrl = photoUrlInput;
                } else {
                    request.setAttribute("error", "Photo URL must start with http:// or https://");
                    request.getRequestDispatcher("/WEB-INF/views/new_tip.jsp").forward(request, response);
                    return;
                }
            }
        } catch (IllegalArgumentException e) {
            request.setAttribute("error", e.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/new_tip.jsp").forward(request, response);
            return;
        }

        boolean requireApproval = "true".equalsIgnoreCase(settingDAO.getValue("require_tip_approval", "true"));
        String status = (!requireApproval || "ADMIN".equalsIgnoreCase(role)) ? "APPROVED" : "PENDING";

        try {
            Tip tip = new Tip(userId, title, description, finalPhotoUrl, status);
            tipDAO.save(tip);

            logDAO.log(userId, username, "TIP_SUBMITTED",
                    "Shared tip '" + title + "' (status: " + status + ").");

            if ("PENDING".equals(status)) {
                response.sendRedirect(request.getContextPath() + "/dashboard?tipPending=true");
            } else {
                response.sendRedirect(request.getContextPath() + "/tips?shared=true");
            }
        } catch (SQLException e) {
            getServletContext().log("Failed to save gardening tip", e);
            request.setAttribute("error", "Database error saving your tip.");
            request.getRequestDispatcher("/WEB-INF/views/new_tip.jsp").forward(request, response);
        }
    }

    private void handleEdit(HttpServletRequest request, HttpServletResponse response,
                            int userId, String username, String role)
            throws ServletException, IOException {
        String idParam = request.getParameter("id");
        String title = trimOrEmpty(request.getParameter("title"));
        String description = trimOrEmpty(request.getParameter("description"));
        String photoUrlInput = trimOrEmpty(request.getParameter("photoUrl"));

        try {
            int tipId = Integer.parseInt(idParam);
            Optional<Tip> tipOpt = tipDAO.findById(tipId);
            if (tipOpt.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Tip not found.");
                return;
            }
            Tip existing = tipOpt.get();
            if (existing.getUserId() != userId && !"ADMIN".equalsIgnoreCase(role)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "You can only edit your own tips.");
                return;
            }

            if (title.length() < 3 || description.length() < 10) {
                request.setAttribute("tip", existing);
                request.setAttribute("error", "Title (min 3 chars) and description (min 10 chars) are required.");
                request.getRequestDispatcher("/WEB-INF/views/edit_tip.jsp").forward(request, response);
                return;
            }

            String finalPhotoUrl = existing.getPhotoUrl();
            String uploadedPath = saveUploadedPhoto(request);
            if (uploadedPath != null) {
                finalPhotoUrl = uploadedPath;
            } else if (!photoUrlInput.isEmpty()) {
                finalPhotoUrl = photoUrlInput;
            }

            existing.setTitle(title);
            existing.setDescription(description);
            existing.setPhotoUrl(finalPhotoUrl);

            boolean requireApproval = "true".equalsIgnoreCase(settingDAO.getValue("require_tip_approval", "true"));
            if (requireApproval && !"ADMIN".equalsIgnoreCase(role)) {
                existing.setStatus("PENDING");
            }

            tipDAO.update(existing);
            logDAO.log(userId, username, "TIP_UPDATED", "Updated tip '" + title + "'.");
            response.sendRedirect(request.getContextPath() + "/dashboard?tipUpdated=true");

        } catch (IllegalArgumentException e) {
            request.setAttribute("error", e.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/edit_tip.jsp").forward(request, response);
        } catch (SQLException e) {
            getServletContext().log("Failed to update tip", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to update tip.");
        }
    }

    private void handleDelete(HttpServletRequest request, HttpServletResponse response,
                              int userId, String username, String role)
            throws IOException {
        String idParam = request.getParameter("id");
        try {
            int tipId = Integer.parseInt(idParam);
            Optional<Tip> tipOpt = tipDAO.findById(tipId);
            if (tipOpt.isPresent()) {
                Tip tip = tipOpt.get();
                if (tip.getUserId() == userId || "ADMIN".equalsIgnoreCase(role)) {
                    tipDAO.delete(tipId);
                    logDAO.log(userId, username, "TIP_DELETED", "Deleted tip '" + tip.getTitle() + "'.");
                }
            }
            response.sendRedirect(request.getContextPath() + "/dashboard?tipDeleted=true");
        } catch (NumberFormatException | SQLException e) {
            response.sendRedirect(request.getContextPath() + "/dashboard");
        }
    }

    private String saveUploadedPhoto(HttpServletRequest request) throws IOException, ServletException {
        Part filePart = null;
        try {
            filePart = request.getPart("photo");
        } catch (Exception ignored) {
            return null;
        }
        if (filePart == null || filePart.getSize() == 0) {
            return null;
        }
        String submitted = filePart.getSubmittedFileName();
        if (submitted == null || submitted.isBlank()) {
            return null;
        }

        int dotIdx = submitted.lastIndexOf('.');
        String ext = (dotIdx >= 0) ? submitted.substring(dotIdx).toLowerCase() : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Only image files (.jpg, .jpeg, .png, .gif, .webp) are allowed.");
        }

        String fileName = "tip_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12) + ext;
        File targetFile = new File(UploadedImageServlet.getUploadDir(), fileName);
        try (InputStream in = filePart.getInputStream()) {
            Files.copy(in, targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        return "/uploads/" + fileName;
    }

    private String trimOrEmpty(String s) {
        return s != null ? s.trim() : "";
    }
}
