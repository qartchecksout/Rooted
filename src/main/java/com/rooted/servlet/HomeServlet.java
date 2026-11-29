package com.rooted.servlet;

import com.rooted.exception.DataAccessException;
import com.rooted.model.Forum;
import com.rooted.model.Journal;
import com.rooted.service.ForumService;
import com.rooted.service.ForumServiceImpl;
import com.rooted.service.JournalService;
import com.rooted.service.JournalServiceImpl;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Controller for the Rooted community homepage.
 * Queries active forums with live thread counts and recent garden journals.
 */
@WebServlet({"/home", "/index"})
public class HomeServlet extends AbstractBaseServlet {

    private final ForumService forumService;
    private final JournalService journalService;

    public HomeServlet() {
        this(new ForumServiceImpl(), new JournalServiceImpl());
    }

    public HomeServlet(ForumService forumService, JournalService journalService) {
        this.forumService = forumService;
        this.journalService = journalService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            List<Forum> forums = forumService.getAllForums();
            List<Journal> recentJournals = journalService.getRecentJournals(5);

            request.setAttribute("forums", forums);
            request.setAttribute("recentJournals", recentJournals);

        } catch (DataAccessException e) {
            getServletContext().log("Failed to load home data from database", e);
            request.setAttribute("error", "Unable to retrieve community data. Please check database connection.");
        }

        request.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(request, response);
    }
}
