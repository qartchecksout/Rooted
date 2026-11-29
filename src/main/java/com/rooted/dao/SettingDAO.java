package com.rooted.dao;

import com.rooted.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Data Access Object for system-wide settings (`settings` table).
 */
public class SettingDAO {

    public Map<String, String> findAllAsMap() throws SQLException {
        Map<String, String> map = new LinkedHashMap<>();
        String sql = "SELECT setting_key, setting_value FROM settings ORDER BY setting_key ASC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("setting_key"), rs.getString("setting_value"));
            }
        }
        return map;
    }

    public String getValue(String key, String defaultValue) {
        String sql = "SELECT setting_value FROM settings WHERE setting_key = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, key);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String val = rs.getString("setting_value");
                    return val != null ? val : defaultValue;
                }
            }
        } catch (SQLException e) {
            System.err.println("[Rooted] Could not read setting '" + key + "': " + e.getMessage());
        }
        return defaultValue;
    }

    public void saveOrUpdate(String key, String value) throws SQLException {
        String updateSql = "UPDATE settings SET setting_value = ? WHERE setting_key = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
            updateStmt.setString(1, value);
            updateStmt.setString(2, key);
            if (updateStmt.executeUpdate() == 0) {
                String insertSql = "INSERT INTO settings (setting_key, setting_value) VALUES (?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                    insertStmt.setString(1, key);
                    insertStmt.setString(2, value);
                    insertStmt.executeUpdate();
                }
            }
        }
    }
}
