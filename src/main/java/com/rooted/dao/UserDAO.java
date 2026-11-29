package com.rooted.dao;

import com.rooted.model.User;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for User entities.
 * Handles database operations for the `users` table.
 */
public class UserDAO extends BaseDAO {

    private static final String USER_SELECT =
            "SELECT id, username, email, password_hash, bio, preferences, role, created_at FROM users ";

    public UserDAO() {
        super();
    }

    public UserDAO(DataSource dataSource) {
        super(dataSource);
    }

    public boolean save(User user) throws SQLException {
        String sql = "INSERT INTO users (username, email, password_hash, bio, preferences, role) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection()) {
            return executeInsertWithGeneratedKey(conn, sql, user, stmt -> {
                stmt.setString(1, user.getUsername());
                stmt.setString(2, user.getEmail());
                stmt.setString(3, user.getPasswordHash());
                stmt.setString(4, user.getBio());
                stmt.setString(5, user.getPreferences());
                stmt.setString(6, user.getRole() != null ? user.getRole() : "GARDENER");
            });
        }
    }

    public Optional<User> findById(int id) throws SQLException {
        return findSingle(USER_SELECT + "WHERE id = ?", stmt -> stmt.setInt(1, id));
    }

    public Optional<User> findByUsername(String username) throws SQLException {
        return findSingle(USER_SELECT + "WHERE username = ?", stmt -> stmt.setString(1, username));
    }

    public Optional<User> findByEmail(String email) throws SQLException {
        return findSingle(USER_SELECT + "WHERE email = ?", stmt -> stmt.setString(1, email));
    }

    public List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = USER_SELECT + "ORDER BY created_at DESC";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                users.add(mapRowToUser(rs));
            }
        }
        return users;
    }

    public boolean updateBio(int userId, String bio) throws SQLException {
        String sql = "UPDATE users SET bio = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, bio);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean updateProfile(int userId, String bio, String preferences) throws SQLException {
        String sql = "UPDATE users SET bio = ?, preferences = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, bio);
            stmt.setString(2, preferences);
            stmt.setInt(3, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean updateUserByAdmin(int userId, String username, String email, String role, String bio)
            throws SQLException {
        String sql = "UPDATE users SET username = ?, email = ?, role = ?, bio = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, email);
            stmt.setString(3, role);
            stmt.setString(4, bio);
            stmt.setInt(5, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean delete(int userId) throws SQLException {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    private Optional<User> findSingle(String sql, StatementBinder binder) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            binder.bind(stmt);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowToUser(rs));
                }
            }
        }
        return Optional.empty();
    }

    private User mapRowToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setBio(rs.getString("bio"));
        user.setPreferences(rs.getString("preferences"));
        String role = rs.getString("role");
        user.setRole(role != null ? role : "GARDENER");
        user.setCreatedAt(readTimestamp(rs, "created_at"));
        return user;
    }
}
