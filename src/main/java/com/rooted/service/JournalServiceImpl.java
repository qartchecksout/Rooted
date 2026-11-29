package com.rooted.service;

import com.rooted.dao.JournalDAO;
import com.rooted.exception.DataAccessException;
import com.rooted.model.Journal;

import javax.sql.DataSource;
import java.util.List;
import java.util.Optional;

/**
 * Default implementation of {@link JournalService}.
 */
public class JournalServiceImpl extends AbstractBaseService implements JournalService {

    private final JournalDAO journalDAO;

    public JournalServiceImpl() {
        this(null, new JournalDAO());
    }

    public JournalServiceImpl(DataSource dataSource, JournalDAO journalDAO) {
        super(dataSource);
        this.journalDAO = journalDAO;
    }

    @Override
    public Optional<Journal> findById(int id) {
        return executeQuery(() -> journalDAO.findById(id), "Failed to load garden journal entry.");
    }

    @Override
    public List<Journal> getRecentJournals(int limit) {
        return executeQuery(() -> journalDAO.findAll(limit), "Failed to load garden journals.");
    }

    @Override
    public List<Journal> getJournalsByUserId(int userId) {
        return executeQuery(() -> journalDAO.findByUserId(userId), "Failed to load user journals.");
    }

    @Override
    public Journal createJournal(int userId, String title, String body) {
        requirePositiveId(userId, "Authenticated user is required.");
        String cleanTitle = requireTrimmedLength(
                title, 3, 255, "Journal title must be between 3 and 255 characters.");
        String cleanBody = requireTrimmedLength(
                body, 5, Integer.MAX_VALUE, "Journal entry content must be at least 5 characters.");

        Journal journal = new Journal(userId, cleanTitle, cleanBody);
        boolean saved = executeQuery(() -> journalDAO.save(journal),
                "Database error occurred while saving your journal.");

        if (!saved || journal.getId() <= 0) {
            throw new DataAccessException("Failed to save journal entry. Please try again.", null);
        }
        return journal;
    }
}
