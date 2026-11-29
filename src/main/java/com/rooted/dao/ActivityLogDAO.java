package com.rooted.dao;

import com.rooted.model.ActivityLog;
import com.rooted.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for audit trail and activity monitoring (`activity_logs` table).
 */
public class ActivityLogDAO {

    /**
     * Records a user or admin action. Never throws so logging cannot break core flows.
     */
    public void log(Integer userId, String username, String action, String details) {
        String sql = "INSERT INTO activity_logs (user_id, username, action, details) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            if (userId != null) {
                stmt.setInt(1, userId);
            } else {
                stmt.setNull(1, Types.INTEGER);
            }
            stmt.setString(2, username != null ? username : "system");
            stmt.setString(3, action);
            stmt.setString(4, details);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[Rooted] Activity log skipped: " + e.getMessage());
        }
    }

    public List<ActivityLog> findRecent(int limit) throws SQLException {
        int max = limit > 0 ? limit : 25;
        List<ActivityLog> list = new ArrayList<>();
        String sql = "SELECT id, user_id, username, action, details, created_at " +
                     "FROM activity_logs ORDER BY created_at DESC LIMIT ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, max);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ActivityLog log = new ActivityLog();
                    log.setId(rs.getInt("id"));
                    int uid = rs.getInt("user_id");
                    log.setUserId(rs.wasNull() ? null : uid);
                    log.setUsername(rs.getString("username"));
                    log.setAction(rs.getString("action"));
                    log.setDetails(rs.getString("details"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) {
                        log.setCreatedAt(ts.toLocalDateTime());
                    }
                    list.add(log);
                }
            }
        }
        return list;
    }
}
