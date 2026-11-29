package com.rooted.dao;

import com.rooted.model.BaseEntity;
import com.rooted.util.DBUtil;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * Abstract base Data Access Object providing pooled connection access,
 * timestamp mapping, and generated-key insertion helpers for concrete DAOs.
 */
public abstract class BaseDAO {

    private final DataSource dataSource;

    protected BaseDAO() {
        this(null);
    }

    protected BaseDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @FunctionalInterface
    protected interface StatementBinder {
        void bind(PreparedStatement stmt) throws SQLException;
    }

    protected Connection getConnection() throws SQLException {
        return (dataSource != null) ? dataSource.getConnection() : DBUtil.getConnection();
    }

    protected LocalDateTime readTimestamp(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return (ts != null) ? ts.toLocalDateTime() : null;
    }

    protected <T extends BaseEntity> boolean executeInsertWithGeneratedKey(
            Connection conn, String sql, T entity, StatementBinder binder) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            binder.bind(stmt);
            int affectedRows = stmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        entity.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }
}
