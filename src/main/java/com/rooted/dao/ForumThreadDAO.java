package com.rooted.dao;

import com.rooted.model.ForumThread;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for discussion threads.
 * Maps to the `threads` table and joins with `users`, `forums`, and `posts`.
 */
public class ForumThreadDAO extends BaseDAO {

    private static final String THREAD_SELECT =
            "SELECT t.id, t.forum_id, t.user_id, t.title, t.created_at, " +
            "       u.username AS author_name, f.name AS forum_name, " +
            "       COUNT(p.id) AS post_count " +
            "FROM threads t " +
            "JOIN users u ON t.user_id = u.id " +
            "JOIN forums f ON t.forum_id = f.id " +
            "LEFT JOIN posts p ON t.id = p.thread_id ";

    private static final String THREAD_GROUP_BY =
            "GROUP BY t.id, t.forum_id, t.user_id, t.title, t.created_at, u.username, f.name ";

    public ForumThreadDAO() {
        super();
    }

    public ForumThreadDAO(DataSource dataSource) {
        super(dataSource);
    }

    /**
     * Inserts a new thread using a newly acquired pooled connection.
     */
    public boolean save(ForumThread thread) throws SQLException {
        try (Connection conn = getConnection()) {
            return save(conn, thread);
        }
    }

    /**
     * Inserts a new thread using the caller-managed JDBC connection (for multi-step transactions).
     */
    public boolean save(Connection conn, ForumThread thread) throws SQLException {
        String sql = "INSERT INTO threads (forum_id, user_id, title) VALUES (?, ?, ?)";
        return executeInsertWithGeneratedKey(conn, sql, thread, stmt -> {
            stmt.setInt(1, thread.getForumId());
            stmt.setInt(2, thread.getUserId());
            stmt.setString(3, thread.getTitle());
        });
    }

    /**
     * Finds a thread by ID, including its author's username, forum name, and post count.
     */
    public Optional<ForumThread> findById(int id) throws SQLException {
        String sql = THREAD_SELECT + "WHERE t.id = ? " + THREAD_GROUP_BY;

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowToThread(rs));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Retrieves all threads in a forum, ordered by most recently created first.
     */
    public List<ForumThread> findByForumId(int forumId) throws SQLException {
        String sql = THREAD_SELECT + "WHERE t.forum_id = ? " + THREAD_GROUP_BY + "ORDER BY t.created_at DESC";
        return queryThreads(sql, stmt -> stmt.setInt(1, forumId));
    }

    /**
     * Retrieves the most recent threads across all forums.
     */
    public List<ForumThread> findRecent(int limit) throws SQLException {
        int max = (limit > 0) ? limit : 20;
        String sql = THREAD_SELECT + THREAD_GROUP_BY + "ORDER BY t.created_at DESC LIMIT ?";
        return queryThreads(sql, stmt -> stmt.setInt(1, max));
    }

    /**
     * Retrieves all threads created by a specific user.
     */
    public List<ForumThread> findByUserId(int userId) throws SQLException {
        String sql = THREAD_SELECT + "WHERE t.user_id = ? " + THREAD_GROUP_BY + "ORDER BY t.created_at DESC";
        return queryThreads(sql, stmt -> stmt.setInt(1, userId));
    }

    private List<ForumThread> queryThreads(String sql, StatementBinder binder) throws SQLException {
        List<ForumThread> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            binder.bind(stmt);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToThread(rs));
                }
            }
        }
        return list;
    }

    private ForumThread mapRowToThread(ResultSet rs) throws SQLException {
        ForumThread thread = new ForumThread();
        thread.setId(rs.getInt("id"));
        thread.setForumId(rs.getInt("forum_id"));
        thread.setUserId(rs.getInt("user_id"));
        thread.setTitle(rs.getString("title"));
        thread.setAuthorName(rs.getString("author_name"));
        thread.setForumName(rs.getString("forum_name"));
        thread.setPostCount(rs.getInt("post_count"));
        thread.setCreatedAt(readTimestamp(rs, "created_at"));
        return thread;
    }
}
