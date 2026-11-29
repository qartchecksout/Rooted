package com.rooted.service;

import com.rooted.dao.ForumThreadDAO;
import com.rooted.dao.JournalDAO;
import com.rooted.dao.UserDAO;
import com.rooted.exception.ResourceNotFoundException;
import com.rooted.model.ForumThread;
import com.rooted.model.Journal;
import com.rooted.model.User;

import javax.sql.DataSource;
import java.util.List;
import java.util.Optional;

/**
 * Default implementation of {@link ProfileService}.
 */
public class ProfileServiceImpl extends AbstractBaseService implements ProfileService {

    private final UserDAO userDAO;
    private final ForumThreadDAO threadDAO;
    private final JournalDAO journalDAO;

    public ProfileServiceImpl() {
        this(null, new UserDAO(), new ForumThreadDAO(), new JournalDAO());
    }

    public ProfileServiceImpl(DataSource dataSource, UserDAO userDAO,
                              ForumThreadDAO threadDAO, JournalDAO journalDAO) {
        super(dataSource);
        this.userDAO = userDAO;
        this.threadDAO = threadDAO;
        this.journalDAO = journalDAO;
    }

    @Override
    public Optional<User> findById(int id) {
        return executeQuery(() -> userDAO.findById(id), "Failed to load member profile.");
    }

    @Override
    public List<User> getAllMembers() {
        return executeQuery(userDAO::findAll, "Failed to load community members.");
    }

    @Override
    public List<ForumThread> getMemberThreads(int userId) {
        return executeQuery(() -> threadDAO.findByUserId(userId), "Failed to load member discussions.");
    }

    @Override
    public List<Journal> getMemberJournals(int userId) {
        return executeQuery(() -> journalDAO.findByUserId(userId), "Failed to load member journals.");
    }

    @Override
    public void updateBio(int userId, String bio) {
        requirePositiveId(userId, "Authenticated user is required.");
        String cleanBio = normalize(bio);
        boolean updated = executeQuery(() -> userDAO.updateBio(userId, cleanBio),
                "Failed to update profile. Please try again.");
        if (!updated) {
            throw new ResourceNotFoundException("Member profile not found.");
        }
    }

    @Override
    public void updateProfile(int userId, String bio, String preferences) {
        requirePositiveId(userId, "Authenticated user is required.");
        String cleanBio = normalize(bio);
        String cleanPrefs = normalize(preferences);
        boolean updated = executeQuery(() -> userDAO.updateProfile(userId, cleanBio, cleanPrefs),
                "Failed to update profile. Please try again.");
        if (!updated) {
            throw new ResourceNotFoundException("Member profile not found.");
        }
    }
}
