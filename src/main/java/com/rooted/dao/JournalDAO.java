package com.rooted.dao;

import com.rooted.model.Journal;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for personal garden journals.
 * Maps to the `journals` table and joins with `users`.
 */
public class JournalDAO extends BaseDAO {

    private static final String JOURNAL_SELECT =
            "SELECT j.id, j.user_id, j.title, j.body, j.created_at, " +
            "       u.username AS author_name " +
            "FROM journals j " +
            "JOIN users u ON j.user_id = u.id ";

    public JournalDAO() {
        super();
    }

    public JournalDAO(DataSource dataSource) {
        super(dataSource);
    }

    /**
     * Persists a new garden journal entry.
     */
    public boolean save(Journal journal) throws SQLException {
        String sql = "INSERT INTO journals (user_id, title, body) VALUES (?, ?, ?)";
        try (Connection conn = getConnection()) {
            return executeInsertWithGeneratedKey(conn, sql, journal, stmt -> {
                stmt.setInt(1, journal.getUserId());
                stmt.setString(2, journal.getTitle());
                stmt.setString(3, journal.getBody());
            });
        }
    }

    /**
     * Finds a single journal entry by ID.
     */
    public Optional<Journal> findById(int id) throws SQLException {
        String sql = JOURNAL_SELECT + "WHERE j.id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowToJournal(rs));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Returns recent journal entries across all members, ordered by creation date descending.
     *
     * @param limit maximum records to return (if <= 0, returns up to 100 entries)
     */
    public List<Journal> findAll(int limit) throws SQLException {
        int max = (limit > 0) ? limit : 100;
        String sql = JOURNAL_SELECT + "ORDER BY j.created_at DESC LIMIT ?";
        return queryJournals(sql, stmt -> stmt.setInt(1, max));
    }

    /**
     * Returns all journal entries written by a specific user.
     */
    public List<Journal> findByUserId(int userId) throws SQLException {
        String sql = JOURNAL_SELECT + "WHERE j.user_id = ? ORDER BY j.created_at DESC";
        return queryJournals(sql, stmt -> stmt.setInt(1, userId));
    }

    private List<Journal> queryJournals(String sql, StatementBinder binder) throws SQLException {
        List<Journal> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            binder.bind(stmt);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToJournal(rs));
                }
            }
        }
        return list;
    }

    private Journal mapRowToJournal(ResultSet rs) throws SQLException {
        Journal journal = new Journal();
        journal.setId(rs.getInt("id"));
        journal.setUserId(rs.getInt("user_id"));
        journal.setTitle(rs.getString("title"));
        journal.setBody(rs.getString("body"));
        journal.setAuthorName(rs.getString("author_name"));
        journal.setCreatedAt(readTimestamp(rs, "created_at"));
        return journal;
    }
}
