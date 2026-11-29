package com.rooted.servlet;

import com.rooted.exception.DataAccessException;
import com.rooted.model.Journal;
import com.rooted.service.JournalService;
import com.rooted.service.JournalServiceImpl;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Controller for browsing community garden journals or viewing an individual entry.
 */
@WebServlet({"/journals", "/journal"})
public class JournalServlet extends AbstractBaseServlet {

    private final JournalService journalService;

    public JournalServlet() {
        this(new JournalServiceImpl());
    }

    public JournalServlet(JournalService journalService) {
        this.journalService = journalService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String idParam = request.getParameter("id");

        try {
            if (idParam != null && !idParam.isEmpty()) {
                int journalId = Integer.parseInt(idParam);
                Optional<Journal> journalOpt = journalService.findById(journalId);

                if (journalOpt.isEmpty()) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "Garden journal entry not found.");
                    return;
                }

                request.setAttribute("journal", journalOpt.get());
                request.getRequestDispatcher("/WEB-INF/views/journal.jsp").forward(request, response);

            } else {
                List<Journal> journals = journalService.getRecentJournals(50);
                request.setAttribute("journals", journals);
                request.getRequestDispatcher("/WEB-INF/views/journals.jsp").forward(request, response);
            }

        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid journal entry ID.");
        } catch (DataAccessException e) {
            getServletContext().log("Database error in JournalServlet", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to load garden journals.");
        }
    }
}
