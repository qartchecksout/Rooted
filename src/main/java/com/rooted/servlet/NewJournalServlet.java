package com.rooted.servlet;

import com.rooted.exception.DataAccessException;
import com.rooted.exception.ValidationException;
import com.rooted.model.Journal;
import com.rooted.service.JournalService;
import com.rooted.service.JournalServiceImpl;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Controller for creating a personal garden journal entry.
 * Protected by AuthFilter and CsrfFilter.
 */
@WebServlet("/journals/new")
public class NewJournalServlet extends AbstractBaseServlet {

    private static final String NEW_JOURNAL_VIEW = "/WEB-INF/views/new_journal.jsp";

    private final JournalService journalService;

    public NewJournalServlet() {
        this(new JournalServiceImpl());
    }

    public NewJournalServlet(JournalService journalService) {
        this.journalService = journalService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.getRequestDispatcher(NEW_JOURNAL_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Integer userId = getAuthenticatedUserId(request);
        if (userId == null) {
            redirectTo(request, response, "/login");
            return;
        }

        String title = trimParam(request, "title");
        String body = trimParam(request, "body");

        request.setAttribute("title", title);
        request.setAttribute("body", body);

        try {
            Journal journal = journalService.createJournal(userId, title, body);
            redirectTo(request, response, "/journals?id=" + journal.getId());

        } catch (ValidationException e) {
            forwardWithError(request, response, NEW_JOURNAL_VIEW, e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error saving journal entry", e);
            forwardWithError(request, response, NEW_JOURNAL_VIEW,
                    "Database error occurred while saving your journal.");
        }
    }
}
