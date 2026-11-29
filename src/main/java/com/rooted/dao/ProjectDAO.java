package com.rooted.dao;

import com.rooted.model.Project;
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
 * Data Access Object for personal gardening projects (`projects` table).
 */
public class ProjectDAO {

    public boolean save(Project project) throws SQLException {
        String sql = "INSERT INTO projects (user_id, title, description, progress_percent, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, project.getUserId());
            stmt.setString(2, project.getTitle());
            stmt.setString(3, project.getDescription());
            stmt.setInt(4, Math.max(0, Math.min(100, project.getProgressPercent())));
            stmt.setString(5, project.getStatus() != null ? project.getStatus() : "In Progress");

            if (stmt.executeUpdate() > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        project.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    public Optional<Project> findById(int id) throws SQLException {
        String sql = "SELECT p.id, p.user_id, p.title, p.description, p.progress_percent, p.status, " +
                     "       p.created_at, p.updated_at, u.username AS author_name " +
                     "FROM projects p JOIN users u ON p.user_id = u.id WHERE p.id = ?";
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

    public List<Project> findByUserId(int userId) throws SQLException {
        List<Project> list = new ArrayList<>();
        String sql = "SELECT p.id, p.user_id, p.title, p.description, p.progress_percent, p.status, " +
                     "       p.created_at, p.updated_at, u.username AS author_name " +
                     "FROM projects p JOIN users u ON p.user_id = u.id " +
                     "WHERE p.user_id = ? ORDER BY p.updated_at DESC";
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

    public boolean update(Project project) throws SQLException {
        String sql = "UPDATE projects SET title = ?, description = ?, progress_percent = ?, status = ? WHERE id = ? AND user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, project.getTitle());
            stmt.setString(2, project.getDescription());
            stmt.setInt(3, Math.max(0, Math.min(100, project.getProgressPercent())));
            stmt.setString(4, project.getStatus());
            stmt.setInt(5, project.getId());
            stmt.setInt(6, project.getUserId());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean delete(int projectId, int userId) throws SQLException {
        String sql = "DELETE FROM projects WHERE id = ? AND user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, projectId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM projects";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }

    private Project mapRow(ResultSet rs) throws SQLException {
        Project p = new Project();
        p.setId(rs.getInt("id"));
        p.setUserId(rs.getInt("user_id"));
        p.setTitle(rs.getString("title"));
        p.setDescription(rs.getString("description"));
        p.setProgressPercent(rs.getInt("progress_percent"));
        p.setStatus(rs.getString("status"));
        p.setAuthorName(rs.getString("author_name"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) p.setCreatedAt(created.toLocalDateTime());
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) p.setUpdatedAt(updated.toLocalDateTime());
        return p;
    }
}
