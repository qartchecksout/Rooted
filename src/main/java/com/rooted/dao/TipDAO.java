package com.rooted.dao;

import com.rooted.model.Tip;
import com.rooted.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for shared gardening tips (`tips` table).
 */
public class TipDAO {

    public boolean save(Tip tip) throws SQLException {
        String sql = "INSERT INTO tips (user_id, title, description, photo_url, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, tip.getUserId());
            stmt.setString(2, tip.getTitle());
            stmt.setString(3, tip.getDescription());
            stmt.setString(4, tip.getPhotoUrl());
            stmt.setString(5, tip.getStatus() != null ? tip.getStatus() : "PENDING");

            if (stmt.executeUpdate() > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        tip.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    public Optional<Tip> findById(int id) throws SQLException {
        String sql = "SELECT t.id, t.user_id, t.title, t.description, t.photo_url, t.status, t.created_at, " +
                     "       u.username AS author_name " +
                     "FROM tips t JOIN users u ON t.user_id = u.id WHERE t.id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<Tip> findApproved() throws SQLException {
        return findByStatus("APPROVED");
    }

    public List<Tip> findByStatus(String status) throws SQLException {
        List<Tip> list = new ArrayList<>();
        String sql = "SELECT t.id, t.user_id, t.title, t.description, t.photo_url, t.status, t.created_at, " +
                     "       u.username AS author_name " +
                     "FROM tips t JOIN users u ON t.user_id = u.id " +
                     "WHERE t.status = ? ORDER BY t.created_at DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Tip> findByUserId(int userId) throws SQLException {
        List<Tip> list = new ArrayList<>();
        String sql = "SELECT t.id, t.user_id, t.title, t.description, t.photo_url, t.status, t.created_at, " +
                     "       u.username AS author_name " +
                     "FROM tips t JOIN users u ON t.user_id = u.id " +
                     "WHERE t.user_id = ? ORDER BY t.created_at DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Tip> findAll() throws SQLException {
        List<Tip> list = new ArrayList<>();
        String sql = "SELECT t.id, t.user_id, t.title, t.description, t.photo_url, t.status, t.created_at, " +
                     "       u.username AS author_name " +
                     "FROM tips t JOIN users u ON t.user_id = u.id ORDER BY t.created_at DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public boolean update(Tip tip) throws SQLException {
        String sql = "UPDATE tips SET title = ?, description = ?, photo_url = ?, status = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, tip.getTitle());
            stmt.setString(2, tip.getDescription());
            stmt.setString(3, tip.getPhotoUrl());
            stmt.setString(4, tip.getStatus());
            stmt.setInt(5, tip.getId());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(int tipId, String status) throws SQLException {
        String sql = "UPDATE tips SET status = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setInt(2, tipId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean delete(int tipId) throws SQLException {
        String sql = "DELETE FROM tips WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, tipId);
            return stmt.executeUpdate() > 0;
        }
    }

    private Tip mapRow(ResultSet rs) throws SQLException {
        Tip tip = new Tip();
        tip.setId(rs.getInt("id"));
        tip.setUserId(rs.getInt("user_id"));
        tip.setTitle(rs.getString("title"));
        tip.setDescription(rs.getString("description"));
        tip.setPhotoUrl(rs.getString("photo_url"));
        tip.setStatus(rs.getString("status"));
        tip.setAuthorName(rs.getString("author_name"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            tip.setCreatedAt(ts.toLocalDateTime());
        }
        return tip;
    }
}
