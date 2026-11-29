package com.rooted.dao;

import com.rooted.model.Post;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for forum posts/replies.
 * Maps to the `posts` table.
 */
public class PostDAO extends BaseDAO {

    public PostDAO() {
        super();
    }

    public PostDAO(DataSource dataSource) {
        super(dataSource);
    }

    /**
     * Inserts a new reply/post into a thread using a pooled connection.
     */
    public boolean save(Post post) throws SQLException {
        try (Connection conn = getConnection()) {
            return save(conn, post);
        }
    }

    /**
     * Inserts a new reply/post using the caller-managed JDBC connection (for multi-step transactions).
     */
    public boolean save(Connection conn, Post post) throws SQLException {
        String sql = "INSERT INTO posts (thread_id, user_id, body) VALUES (?, ?, ?)";
        return executeInsertWithGeneratedKey(conn, sql, post, stmt -> {
            stmt.setInt(1, post.getThreadId());
            stmt.setInt(2, post.getUserId());
            stmt.setString(3, post.getBody());
        });
    }

    /**
     * Retrieves all posts in a thread in chronological order (oldest first).
     */
    public List<Post> findByThreadId(int threadId) throws SQLException {
        List<Post> posts = new ArrayList<>();
        String sql = "SELECT p.id, p.thread_id, p.user_id, p.body, p.created_at, " +
                     "       u.username AS author_name " +
                     "FROM posts p " +
                     "JOIN users u ON p.user_id = u.id " +
                     "WHERE p.thread_id = ? " +
                     "ORDER BY p.created_at ASC";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, threadId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    posts.add(mapRowToPost(rs));
                }
            }
        }
        return posts;
    }

    /**
     * Returns the total count of posts in a thread.
     */
    public int countByThreadId(int threadId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM posts WHERE thread_id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, threadId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    private Post mapRowToPost(ResultSet rs) throws SQLException {
        Post post = new Post();
        post.setId(rs.getInt("id"));
        post.setThreadId(rs.getInt("thread_id"));
        post.setUserId(rs.getInt("user_id"));
        post.setBody(rs.getString("body"));
        post.setAuthorName(rs.getString("author_name"));
        post.setCreatedAt(readTimestamp(rs, "created_at"));
        return post;
    }
}
