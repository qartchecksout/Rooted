package com.rooted.util;

import com.rooted.dao.SettingDAO;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

/**
 * Automatically initializes the database schema and starter data when the
 * web application starts up (works on both MySQL and Embedded H2 fallback).
 */
@WebListener
public class AppBootstrapListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        DBUtil.init();
        sce.getServletContext().setAttribute("dbMode", DBUtil.getDbMode());

        try (Connection conn = DBUtil.getConnection()) {
            createSchemaIfNeeded(conn);
            ensureColumnExists(conn, "users", "role", "VARCHAR(20) NOT NULL DEFAULT 'GARDENER'");
            ensureColumnExists(conn, "users", "preferences", "VARCHAR(255) DEFAULT NULL");
            seedForumsIfEmpty(conn);
            ensureAdminExists(conn);
            seedStarterContentIfNoGardeners(conn);
            seedDefaultSettings(conn);

            // Load system settings into ServletContext for global site customization
            Map<String, String> settings = new SettingDAO().findAllAsMap();
            sce.getServletContext().setAttribute("siteTitle", settings.getOrDefault("site_title", "Rooted — A Gardening Community"));
            sce.getServletContext().setAttribute("communityNotice", settings.getOrDefault("community_notice", ""));
        } catch (SQLException e) {
            sce.getServletContext().log("[Rooted] Failed to initialize database schema", e);
            System.err.println("[Rooted] Database bootstrap error: " + e.getMessage());
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        DBUtil.shutdown();
    }

    private void createSchemaIfNeeded(Connection conn) throws SQLException {
        String[] ddlStatements = {
            "CREATE TABLE IF NOT EXISTS users (" +
            "    id            INT          NOT NULL AUTO_INCREMENT," +
            "    username      VARCHAR(50)  NOT NULL UNIQUE," +
            "    email         VARCHAR(150) NOT NULL UNIQUE," +
            "    password_hash VARCHAR(255) NOT NULL," +
            "    bio           TEXT         DEFAULT NULL," +
            "    preferences   VARCHAR(255) DEFAULT NULL," +
            "    role          VARCHAR(20)  NOT NULL DEFAULT 'GARDENER'," +
            "    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            "    PRIMARY KEY (id)" +
            ")",

            "CREATE TABLE IF NOT EXISTS forums (" +
            "    id          INT          NOT NULL AUTO_INCREMENT," +
            "    name        VARCHAR(100) NOT NULL," +
            "    slug        VARCHAR(100) NOT NULL UNIQUE," +
            "    description VARCHAR(255) DEFAULT NULL," +
            "    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            "    PRIMARY KEY (id)" +
            ")",

            "CREATE TABLE IF NOT EXISTS threads (" +
            "    id         INT          NOT NULL AUTO_INCREMENT," +
            "    forum_id   INT          NOT NULL," +
            "    user_id    INT          NOT NULL," +
            "    title      VARCHAR(255) NOT NULL," +
            "    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            "    PRIMARY KEY (id)," +
            "    FOREIGN KEY (forum_id) REFERENCES forums(id) ON DELETE CASCADE," +
            "    FOREIGN KEY (user_id)  REFERENCES users(id)  ON DELETE CASCADE" +
            ")",

            "CREATE TABLE IF NOT EXISTS posts (" +
            "    id         INT      NOT NULL AUTO_INCREMENT," +
            "    thread_id  INT      NOT NULL," +
            "    user_id    INT      NOT NULL," +
            "    body       TEXT     NOT NULL," +
            "    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            "    PRIMARY KEY (id)," +
            "    FOREIGN KEY (thread_id) REFERENCES threads(id) ON DELETE CASCADE," +
            "    FOREIGN KEY (user_id)   REFERENCES users(id)   ON DELETE CASCADE" +
            ")",

            "CREATE TABLE IF NOT EXISTS journals (" +
            "    id         INT          NOT NULL AUTO_INCREMENT," +
            "    user_id    INT          NOT NULL," +
            "    title      VARCHAR(255) NOT NULL," +
            "    body       TEXT         NOT NULL," +
            "    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            "    PRIMARY KEY (id)," +
            "    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE" +
            ")",

            "CREATE TABLE IF NOT EXISTS tips (" +
            "    id          INT          NOT NULL AUTO_INCREMENT," +
            "    user_id     INT          NOT NULL," +
            "    title       VARCHAR(255) NOT NULL," +
            "    description TEXT         NOT NULL," +
            "    photo_url   VARCHAR(500) DEFAULT NULL," +
            "    status      VARCHAR(20)  NOT NULL DEFAULT 'PENDING'," +
            "    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            "    PRIMARY KEY (id)," +
            "    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE" +
            ")",

            "CREATE TABLE IF NOT EXISTS projects (" +
            "    id               INT          NOT NULL AUTO_INCREMENT," +
            "    user_id          INT          NOT NULL," +
            "    title            VARCHAR(255) NOT NULL," +
            "    description      TEXT         NOT NULL," +
            "    progress_percent INT          NOT NULL DEFAULT 0," +
            "    status           VARCHAR(50)  NOT NULL DEFAULT 'In Progress'," +
            "    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            "    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
            "    PRIMARY KEY (id)," +
            "    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE" +
            ")",

            "CREATE TABLE IF NOT EXISTS settings (" +
            "    id            INT          NOT NULL AUTO_INCREMENT," +
            "    setting_key   VARCHAR(100) NOT NULL UNIQUE," +
            "    setting_value TEXT         DEFAULT NULL," +
            "    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
            "    PRIMARY KEY (id)" +
            ")",

            "CREATE TABLE IF NOT EXISTS activity_logs (" +
            "    id         INT          NOT NULL AUTO_INCREMENT," +
            "    user_id    INT          DEFAULT NULL," +
            "    username   VARCHAR(50)  NOT NULL," +
            "    action     VARCHAR(100) NOT NULL," +
            "    details    VARCHAR(500) DEFAULT NULL," +
            "    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            "    PRIMARY KEY (id)" +
            ")"
        };

        try (Statement stmt = conn.createStatement()) {
            for (String ddl : ddlStatements) {
                stmt.execute(ddl);
            }
        }
    }

    /**
     * Cross-DB safe column migration (MySQL 8 does not support ADD COLUMN IF NOT EXISTS).
     */
    private void ensureColumnExists(Connection conn, String table, String column, String definition)
            throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        String catalog = conn.getCatalog();
        try (ResultSet cols = meta.getColumns(catalog, null, table, column)) {
            if (cols.next()) {
                return;
            }
        }
        try (ResultSet colsUpper = meta.getColumns(catalog, null, table.toUpperCase(), column.toUpperCase())) {
            if (colsUpper.next()) {
                return;
            }
        }
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    private void seedForumsIfEmpty(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM forums")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        String insertForum = "INSERT INTO forums (name, slug, description) VALUES (?, ?, ?)";
        String[][] defaults = {
            {"The Potting Shed", "potting-shed", "Beginner questions and growing advice"},
            {"Plant SOS", "plant-sos", "Pests, yellow leaves and plant troubles"},
            {"Show Your Patch", "show-your-patch", "Garden tours, projects and little victories"}
        };

        try (PreparedStatement ps = conn.prepareStatement(insertForum)) {
            for (String[] row : defaults) {
                ps.setString(1, row[0]);
                ps.setString(2, row[1]);
                ps.setString(3, row[2]);
                ps.executeUpdate();
            }
        }
        System.out.println("[Rooted] Seeded default discussion boards.");
    }

    private void ensureAdminExists(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        // Check if 'admin' username already exists (e.g., before role migration)
        try (PreparedStatement check = conn.prepareStatement("SELECT id FROM users WHERE username = 'admin'")) {
            try (ResultSet rs = check.executeQuery()) {
                if (rs.next()) {
                    try (PreparedStatement upd = conn.prepareStatement("UPDATE users SET role = 'ADMIN' WHERE id = ?")) {
                        upd.setInt(1, rs.getInt(1));
                        upd.executeUpdate();
                    }
                    return;
                }
            }
        }

        String adminHash = PasswordUtil.hashPassword("admin123");
        String insertAdmin = "INSERT INTO users (username, email, password_hash, bio, preferences, role) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertAdmin)) {
            ps.setString(1, "admin");
            ps.setString(2, "admin@rooted.garden");
            ps.setString(3, adminHash);
            ps.setString(4, "Platform administrator overseeing community discussions, tips, and settings.");
            ps.setString(5, "Moderation & System Administration");
            ps.setString(6, "ADMIN");
            ps.executeUpdate();
        }
        System.out.println("[Rooted] Seeded admin account (admin / admin123).");
    }

    private void seedStarterContentIfNoGardeners(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users WHERE role <> 'ADMIN'")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        int userId = -1;
        String demoHash = PasswordUtil.hashPassword("garden123");
        String insertUser = "INSERT INTO users (username, email, password_hash, bio, preferences, role) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertUser, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "FernAndFound");
            ps.setString(2, "fern@rooted.garden");
            ps.setString(3, demoHash);
            ps.setString(4, "Balcony cherry tomatoes, basil pots, and learning something new every season.");
            ps.setString(5, "Container & Balcony Gardening · Organic Compost");
            ps.setString(6, "GARDENER");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    userId = keys.getInt(1);
                }
            }
        }

        if (userId <= 0) {
            return;
        }

        int firstForumId = 1;
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id FROM forums ORDER BY id ASC LIMIT 1")) {
            if (rs.next()) {
                firstForumId = rs.getInt(1);
            }
        }

        int threadId = -1;
        String insertThread = "INSERT INTO threads (forum_id, user_id, title) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertThread, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, firstForumId);
            ps.setInt(2, userId);
            ps.setString(3, "Welcome to Rooted! What are you growing right now?");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    threadId = keys.getInt(1);
                }
            }
        }

        if (threadId > 0) {
            String insertPost = "INSERT INTO posts (thread_id, user_id, body) VALUES (?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertPost)) {
                ps.setInt(1, threadId);
                ps.setInt(2, userId);
                ps.setString(3, "Pull up a chair and tell us about your current plants, windowsills, or backyard beds. Everyone starts somewhere!");
                ps.executeUpdate();
            }
        }

        String insertJournal = "INSERT INTO journals (user_id, title, body) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertJournal)) {
            ps.setInt(1, userId);
            ps.setString(2, "My first balcony tomato plant");
            ps.setString(3, "Three weeks in, and I finally have my first tiny green tomatoes!\n\nWatering every morning before the sun hits the railing has made a huge difference, and pinching off the lower suckers kept the plant nice and airy.");
            ps.executeUpdate();
        }

        // Seed 1 approved tip + 1 pending tip so moderation queue can be demonstrated immediately
        String insertTip = "INSERT INTO tips (user_id, title, description, status) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertTip)) {
            ps.setInt(1, userId);
            ps.setString(2, "Coffee Grounds as Gentle Fertiliser");
            ps.setString(3, "Used coffee grounds add organic matter and mild nitrogen for acid-loving plants like tomatoes, roses, and blueberries. Sprinkle a thin layer around the soil base and water in.");
            ps.setString(4, "APPROVED");
            ps.executeUpdate();

            ps.setInt(1, userId);
            ps.setString(2, "Cinnamon Powder to Prevent Seedling Damping-Off");
            ps.setString(3, "Lightly dusting seed-starting trays with ground cinnamon helps deter fungal damping-off naturally without harsh chemicals.");
            ps.setString(4, "PENDING");
            ps.executeUpdate();
        }

        String insertProject = "INSERT INTO projects (user_id, title, description, progress_percent, status) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertProject)) {
            ps.setInt(1, userId);
            ps.setString(2, "Balcony Tomato & Basil Station");
            ps.setString(3, "Setting up a sunny railing grow station with two cherry tomato plants, companion basil, and drip bottles.");
            ps.setInt(4, 65);
            ps.setString(5, "In Progress");
            ps.executeUpdate();
        }

        String insertLog = "INSERT INTO activity_logs (user_id, username, action, details) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertLog)) {
            ps.setInt(1, userId);
            ps.setString(2, "FernAndFound");
            ps.setString(3, "TIP_SUBMITTED");
            ps.setString(4, "Submitted tip 'Cinnamon Powder to Prevent Seedling Damping-Off' for moderation.");
            ps.executeUpdate();
        }

        System.out.println("[Rooted] Seeded starter gardener (FernAndFound / garden123) and welcome posts.");
    }

    private void seedDefaultSettings(Connection conn) throws SQLException {
        String[][] defaults = {
            {"site_title",           "Rooted — A Gardening Community"},
            {"registration_open",    "true"},
            {"require_tip_approval", "true"},
            {"community_notice",     "Everyone starts somewhere. Be kind, stay curious, and help someone else's garden grow."}
        };
        String checkSql = "SELECT COUNT(*) FROM settings WHERE setting_key = ?";
        String insertSql = "INSERT INTO settings (setting_key, setting_value) VALUES (?, ?)";

        for (String[] kv : defaults) {
            boolean exists = false;
            try (PreparedStatement check = conn.prepareStatement(checkSql)) {
                check.setString(1, kv[0]);
                try (ResultSet rs = check.executeQuery()) {
                    exists = rs.next() && rs.getInt(1) > 0;
                }
            }
            if (!exists) {
                try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                    ins.setString(1, kv[0]);
                    ins.setString(2, kv[1]);
                    ins.executeUpdate();
                }
            }
        }
    }
}
