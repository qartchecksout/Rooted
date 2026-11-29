package com.rooted.service;

import com.rooted.dao.ForumDAO;
import com.rooted.dao.ForumThreadDAO;
import com.rooted.dao.PostDAO;
import com.rooted.exception.ResourceNotFoundException;
import com.rooted.model.Forum;
import com.rooted.model.ForumThread;
import com.rooted.model.Post;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Default implementation of {@link ForumService}.
 * Coordinates forum lookups, thread creation (inside a single JDBC transaction), and replies.
 */
public class ForumServiceImpl extends AbstractBaseService implements ForumService {

    private final ForumDAO forumDAO;
    private final ForumThreadDAO threadDAO;
    private final PostDAO postDAO;

    public ForumServiceImpl() {
        this(null, new ForumDAO(), new ForumThreadDAO(), new PostDAO());
    }

    public ForumServiceImpl(DataSource dataSource, ForumDAO forumDAO,
                            ForumThreadDAO threadDAO, PostDAO postDAO) {
        super(dataSource);
        this.forumDAO = forumDAO;
        this.threadDAO = threadDAO;
        this.postDAO = postDAO;
    }

    @Override
    public List<Forum> getAllForums() {
        return executeQuery(forumDAO::findAll, "Failed to load discussion boards.");
    }

    @Override
    public Optional<Forum> getForumById(int id) {
        return executeQuery(() -> forumDAO.findById(id), "Failed to load forum board.");
    }

    @Override
    public Optional<Forum> getForumBySlug(String slug) {
        return executeQuery(() -> forumDAO.findBySlug(slug), "Failed to load forum board.");
    }

    @Override
    public List<ForumThread> getRecentThreads(int limit) {
        return executeQuery(() -> threadDAO.findRecent(limit), "Failed to load recent threads.");
    }

    @Override
    public List<ForumThread> getThreadsByForumId(int forumId) {
        return executeQuery(() -> threadDAO.findByForumId(forumId), "Failed to load forum threads.");
    }

    @Override
    public Optional<ForumThread> getThreadById(int threadId) {
        return executeQuery(() -> threadDAO.findById(threadId), "Failed to load thread details.");
    }

    @Override
    public List<Post> getPostsByThreadId(int threadId) {
        return executeQuery(() -> postDAO.findByThreadId(threadId), "Failed to load thread replies.");
    }

    @Override
    public ForumThread createThreadWithInitialPost(int forumId, int userId, String title, String body) {
        requirePositiveId(forumId, "Please select a valid discussion board.");
        requirePositiveId(userId, "Authenticated user is required.");
        String cleanTitle = requireTrimmedLength(
                title, 5, 255, "Title must be between 5 and 255 characters long.");
        String cleanBody = requireTrimmedLength(
                body, 5, Integer.MAX_VALUE, "Your post content must be at least 5 characters long.");

        Optional<Forum> forumOpt = getForumById(forumId);
        if (forumOpt.isEmpty()) {
            throw new ResourceNotFoundException("Selected discussion board does not exist.");
        }

        return executeInTransaction(conn -> {
            ForumThread thread = new ForumThread(forumId, userId, cleanTitle);
            if (!threadDAO.save(conn, thread) || thread.getId() <= 0) {
                throw new SQLException("Failed to insert discussion thread.");
            }

            Post initialPost = new Post(thread.getId(), userId, cleanBody);
            if (!postDAO.save(conn, initialPost) || initialPost.getId() <= 0) {
                throw new SQLException("Failed to insert initial post for thread " + thread.getId());
            }

            return thread;
        }, "Database error occurred while saving your discussion.");
    }

    @Override
    public Post addReply(int threadId, int userId, String body) {
        requirePositiveId(threadId, "Invalid thread ID.");
        requirePositiveId(userId, "Authenticated user is required.");
        String cleanBody = requireNonBlank(body, "Reply content cannot be empty.");

        if (getThreadById(threadId).isEmpty()) {
            throw new ResourceNotFoundException("Discussion thread not found.");
        }

        Post post = new Post(threadId, userId, cleanBody);
        boolean saved = executeQuery(() -> postDAO.save(post), "Database error saving reply.");
        if (!saved) {
            throw new com.rooted.exception.DataAccessException("Failed to save reply.", null);
        }
        return post;
    }
}
