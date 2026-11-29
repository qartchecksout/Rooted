package com.rooted.servlet;

import com.rooted.dao.TipDAO;
import com.rooted.model.Tip;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Controller for viewing community-approved gardening tips.
 */
@WebServlet({"/tips", "/tip"})
public class TipServlet extends HttpServlet {

    private final TipDAO tipDAO = new TipDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String idParam = request.getParameter("id");

        try {
            if (idParam != null && !idParam.isEmpty()) {
                int tipId = Integer.parseInt(idParam);
                Optional<Tip> tipOpt = tipDAO.findById(tipId);
                if (tipOpt.isEmpty()) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "Gardening tip not found.");
                    return;
                }
                Tip tip = tipOpt.get();
                // Non-approved tips are only visible to author or admin
                if (!"APPROVED".equalsIgnoreCase(tip.getStatus())) {
                    Integer uid = request.getSession(false) != null
                            ? (Integer) request.getSession(false).getAttribute("userId")
                            : null;
                    String role = request.getSession(false) != null
                            ? (String) request.getSession(false).getAttribute("role")
                            : null;
                    boolean isOwnerOrAdmin = (uid != null && uid == tip.getUserId()) || "ADMIN".equalsIgnoreCase(role);
                    if (!isOwnerOrAdmin) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND, "Gardening tip not found.");
                        return;
                    }
                }
                request.setAttribute("tip", tip);
                request.getRequestDispatcher("/WEB-INF/views/tip.jsp").forward(request, response);
                return;
            }

            List<Tip> tips = tipDAO.findApproved();
            request.setAttribute("tips", tips);
            request.getRequestDispatcher("/WEB-INF/views/tips.jsp").forward(request, response);

        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid tip ID.");
        } catch (SQLException e) {
            getServletContext().log("Database error in TipServlet", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to load gardening tips.");
        }
    }
}
