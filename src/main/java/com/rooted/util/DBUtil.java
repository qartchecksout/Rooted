package com.rooted.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * DBUtil — central pooled JDBC DataSource helper for Rooted.
 *
 * Resolution order:
 *   1. Java system property override (rooted.db.url, primarily for automated tests)
 *   2. Environment variables (ROOTED_DB_URL, ROOTED_DB_USER, ROOTED_DB_PASSWORD)
 *   3. src/main/resources/db.properties (MySQL) — if present and reachable
 *   4. Automatic fallback to Embedded H2 (MySQL compatibility mode) so the app
 *      works out of the box on any laptop with zero MySQL setup.
 */
public final class DBUtil {

    private static final String DEFAULT_MYSQL_DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String H2_DRIVER = "org.h2.Driver";
    private static final int DEFAULT_MAX_POOL_SIZE = 10;
    private static final int DEFAULT_MIN_IDLE = 2;

    private static volatile boolean initialized = false;
    private static volatile HikariDataSource dataSource;
    private static String dbMode = "Uninitialized";
    private static boolean usingEmbeddedDb = false;

    private static synchronized void ensureInitialized() {
        if (initialized && dataSource != null && !dataSource.isClosed()) {
            return;
        }

        // 1. Optional system property override (useful for isolated tests)
        String propUrl = System.getProperty("rooted.db.url");
        if (propUrl != null && !propUrl.isBlank()) {
            String propDriver = System.getProperty("rooted.db.driver", H2_DRIVER);
            String propUser = System.getProperty("rooted.db.user", "sa");
            String propPass = System.getProperty("rooted.db.password", "");
            dataSource = createHikariDataSource(propDriver, propUrl.trim(), propUser, propPass);
            usingEmbeddedDb = propUrl.startsWith("jdbc:h2:");
            dbMode = usingEmbeddedDb ? "Embedded Local DB (H2)" : "Configured JDBC";
            initialized = true;
            return;
        }

        // 2. Check environment variables
        String envUrl = System.getenv("ROOTED_DB_URL");
        String envUser = System.getenv("ROOTED_DB_USER");
        String envPass = System.getenv("ROOTED_DB_PASSWORD");

        if (envUrl != null && !envUrl.isBlank()) {
            String driver = System.getenv("ROOTED_DB_DRIVER");
            if (tryConfigureMySql(
                    (driver != null && !driver.isBlank()) ? driver.trim() : DEFAULT_MYSQL_DRIVER,
                    envUrl.trim(),
                    envUser != null ? envUser : "root",
                    envPass != null ? envPass : "")) {
                initialized = true;
                return;
            }
        }

        // 3. Check db.properties on classpath
        Properties props = new Properties();
        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
                String driver = props.getProperty("db.driver", DEFAULT_MYSQL_DRIVER).trim();
                String url = props.getProperty("db.url", "").trim();
                String user = props.getProperty("db.username", "root").trim();
                String pass = props.getProperty("db.password", "");

                if (!url.isEmpty() && !"YOUR_PASSWORD_HERE".equals(pass)) {
                    if (tryConfigureMySql(driver, url, user, pass)) {
                        initialized = true;
                        return;
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("[Rooted] Could not read db.properties: " + e.getMessage());
        }

        // 4. Fallback to Embedded H2 (MySQL compatibility mode)
        configureEmbeddedH2();
        initialized = true;
    }

    private static boolean tryConfigureMySql(String driver, String url, String user, String pass) {
        try {
            Class.forName(driver);
            String targetUrl = ensureUtf8Params(url);

            try (Connection probe = DriverManager.getConnection(targetUrl, user, pass)) {
                // Reachable; initialize pooled DataSource
                dataSource = createHikariDataSource(driver, targetUrl, user, pass);
                usingEmbeddedDb = false;
                dbMode = "MySQL (HikariCP Pool)";
                System.out.println("[Rooted] Connected to MySQL database via HikariCP pool.");
                return true;
            } catch (SQLException firstErr) {
                // If database doesn't exist yet (Unknown database 'rooted_db'), create it automatically
                if (firstErr.getMessage() != null && firstErr.getMessage().contains("Unknown database")) {
                    int slashIdx = targetUrl.indexOf('/', targetUrl.indexOf("://") + 3);
                    int qIdx = targetUrl.indexOf('?', slashIdx);
                    if (slashIdx > 0) {
                        String dbName = (qIdx > 0)
                                ? targetUrl.substring(slashIdx + 1, qIdx)
                                : targetUrl.substring(slashIdx + 1);
                        String serverUrl = targetUrl.substring(0, slashIdx + 1)
                                + (qIdx > 0 ? targetUrl.substring(qIdx) : "");

                        try (Connection serverConn = DriverManager.getConnection(serverUrl, user, pass);
                             Statement stmt = serverConn.createStatement()) {
                            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + dbName
                                    + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
                        }
                        try (Connection probe = DriverManager.getConnection(targetUrl, user, pass)) {
                            dataSource = createHikariDataSource(driver, targetUrl, user, pass);
                            usingEmbeddedDb = false;
                            dbMode = "MySQL (HikariCP Pool)";
                            System.out.println("[Rooted] Created & connected to MySQL database '" + dbName + "' via HikariCP pool.");
                            return true;
                        }
                    }
                }
                System.err.println("[Rooted] MySQL unavailable (" + firstErr.getMessage()
                        + "). Falling back to embedded local database...");
                return false;
            }
        } catch (ClassNotFoundException | SQLException e) {
            System.err.println("[Rooted] MySQL setup skipped (" + e.getMessage()
                    + "). Falling back to embedded local database...");
            return false;
        }
    }

    private static String ensureUtf8Params(String url) {
        if (!url.startsWith("jdbc:mysql:")) {
            return url;
        }
        StringBuilder sb = new StringBuilder(url);
        if (!url.contains("?")) {
            sb.append("?useUnicode=true&characterEncoding=UTF-8");
        } else if (!url.contains("characterEncoding=")) {
            sb.append("&useUnicode=true&characterEncoding=UTF-8");
        }
        return sb.toString();
    }

    private static void configureEmbeddedH2() {
        try {
            Class.forName(H2_DRIVER);
            String dataDir = System.getProperty("user.home") + File.separator + ".rooted";
            new File(dataDir).mkdirs();
            String dbPath = new File(dataDir, "rooted_db").getAbsolutePath();

            String h2Url = "jdbc:h2:file:" + dbPath
                    + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE";
            dataSource = createHikariDataSource(H2_DRIVER, h2Url, "sa", "");
            usingEmbeddedDb = true;
            dbMode = "Embedded Local DB (H2, HikariCP Pool)";
            System.out.println("[Rooted] Using Embedded Local DB (H2 MySQL mode) with HikariCP pool at: " + dbPath);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Neither MySQL nor H2 JDBC driver could be loaded.", e);
        }
    }

    private static HikariDataSource createHikariDataSource(String driverClass, String jdbcUrl,
                                                           String username, String password) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("RootedHikariPool");
        config.setDriverClassName(driverClass);
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(DEFAULT_MAX_POOL_SIZE);
        config.setMinimumIdle(DEFAULT_MIN_IDLE);
        config.setConnectionTimeout(10_000L);
        config.setIdleTimeout(300_000L);
        config.setMaxLifetime(1_800_000L);
        config.setAutoCommit(true);

        if (jdbcUrl.startsWith("jdbc:mysql:")) {
            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "250");
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        }

        return new HikariDataSource(config);
    }

    /**
     * Initializes the pooled DataSource early (typically called by AppBootstrapListener).
     */
    public static void init() {
        ensureInitialized();
    }

    /**
     * Returns the active pooled {@link DataSource}.
     */
    public static DataSource getDataSource() {
        ensureInitialized();
        return dataSource;
    }

    /**
     * Borrows a JDBC {@link Connection} from the pooled {@link DataSource}.
     * Closing the returned connection returns it to the pool.
     */
    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    public static String getDbMode() {
        ensureInitialized();
        return dbMode;
    }

    public static boolean isUsingEmbeddedDb() {
        ensureInitialized();
        return usingEmbeddedDb;
    }

    /**
     * Gracefully shuts down the underlying connection pool (called on application shutdown).
     */
    public static synchronized void shutdown() {
        if (dataSource != null) {
            try {
                dataSource.close();
            } finally {
                dataSource = null;
                initialized = false;
                dbMode = "Uninitialized";
            }
        }
    }

    public static void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }

    private DBUtil() {}
}
