package com.rooted.service;

import com.rooted.exception.DataAccessException;
import com.rooted.exception.ValidationException;
import com.rooted.util.DBUtil;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Abstract base class for Rooted services providing shared input validation,
 * exception translation, and single-connection JDBC transaction management.
 */
public abstract class AbstractBaseService implements Service {

    private final DataSource dataSource;

    protected AbstractBaseService() {
        this(null);
    }

    protected AbstractBaseService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @FunctionalInterface
    protected interface SqlWork<T> {
        T execute() throws SQLException;
    }

    @FunctionalInterface
    protected interface TransactionWork<T> {
        T execute(Connection conn) throws SQLException;
    }

    protected Connection openConnection() throws SQLException {
        return (dataSource != null) ? dataSource.getConnection() : DBUtil.getConnection();
    }

    protected <T> T executeQuery(SqlWork<T> work, String errorMessage) {
        try {
            return work.execute();
        } catch (SQLException e) {
            throw new DataAccessException(errorMessage, e);
        }
    }

    /**
     * Executes work inside a single JDBC transaction, committing on success
     * and rolling back automatically on any failure.
     */
    protected <T> T executeInTransaction(TransactionWork<T> work, String errorMessage) {
        Connection conn = null;
        boolean previousAutoCommit = true;
        try {
            conn = openConnection();
            previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            T result = work.execute(conn);
            conn.commit();
            return result;
        } catch (SQLException | RuntimeException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
            }
            if (e instanceof RuntimeException re && !(e instanceof DataAccessException)) {
                throw re;
            }
            throw new DataAccessException(errorMessage, e);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                }
                DBUtil.closeQuietly(conn);
            }
        }
    }

    protected String normalize(String value) {
        return (value != null) ? value.trim() : "";
    }

    protected String requireNonBlank(String value, String errorMessage) {
        String trimmed = normalize(value);
        if (trimmed.isEmpty()) {
            throw new ValidationException(errorMessage);
        }
        return trimmed;
    }

    protected String requireTrimmedLength(String value, int min, int max, String errorMessage) {
        String trimmed = normalize(value);
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new ValidationException(errorMessage);
        }
        return trimmed;
    }

    protected int requirePositiveId(int id, String errorMessage) {
        if (id <= 0) {
            throw new ValidationException(errorMessage);
        }
        return id;
    }
}
