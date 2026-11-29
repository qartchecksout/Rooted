package com.rooted;

import com.rooted.dao.ForumDAO;
import com.rooted.dao.ForumThreadDAO;
import com.rooted.dao.JournalDAO;
import com.rooted.dao.PostDAO;
import com.rooted.dao.UserDAO;
import com.rooted.exception.AuthenticationException;
import com.rooted.exception.DataAccessException;
import com.rooted.exception.ValidationException;
import com.rooted.model.AuthoredContent;
import com.rooted.model.BaseEntity;
import com.rooted.model.ForumThread;
import com.rooted.model.Journal;
import com.rooted.model.Post;
import com.rooted.model.User;
import com.rooted.service.AuthService;
import com.rooted.service.AuthServiceImpl;
import com.rooted.service.ForumService;
import com.rooted.service.ForumServiceImpl;
import com.rooted.service.JournalService;
import com.rooted.service.JournalServiceImpl;
import com.rooted.service.ProfileService;
import com.rooted.service.ProfileServiceImpl;
import com.rooted.util.DBUtil;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServiceAndTransactionTest {

    private static final String TEST_H2_URL =
            "jdbc:h2:mem:rooted_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1";

    private AuthService authService;
    private ForumService forumService;
    private JournalService journalService;
    private ProfileService profileService;

    @BeforeAll
    static void initPoolAndSchema() throws SQLException {
        System.setProperty("rooted.db.url", TEST_H2_URL);
        System.setProperty("rooted.db.driver", "org.h2.Driver");
        System.setProperty("rooted.db.user", "sa");
        System.setProperty("rooted.db.password", "");
        DBUtil.shutdown();
        DBUtil.init();

        try (Connection conn = DBUtil.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
                    "username VARCHAR(50) NOT NULL UNIQUE, " +
                    "email VARCHAR(150) NOT NULL UNIQUE, " +
                    "password_hash VARCHAR(255) NOT NULL, " +
                    "bio TEXT DEFAULT NULL, " +
                    "preferences VARCHAR(255) DEFAULT NULL, " +
                    "role VARCHAR(20) NOT NULL DEFAULT 'GARDENER', " +
                    "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            stmt.execute("CREATE TABLE IF NOT EXISTS forums (" +
                    "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
                    "name VARCHAR(100) NOT NULL, " +
                    "slug VARCHAR(100) NOT NULL UNIQUE, " +
                    "description VARCHAR(255) DEFAULT NULL, " +
                    "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            stmt.execute("CREATE TABLE IF NOT EXISTS threads (" +
                    "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
                    "forum_id INT NOT NULL, " +
                    "user_id INT NOT NULL, " +
                    "title VARCHAR(255) NOT NULL, " +
                    "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (forum_id) REFERENCES forums(id) ON DELETE CASCADE, " +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE)");
            stmt.execute("CREATE TABLE IF NOT EXISTS posts (" +
                    "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
                    "thread_id INT NOT NULL, " +
                    "user_id INT NOT NULL, " +
                    "body TEXT NOT NULL, " +
                    "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (thread_id) REFERENCES threads(id) ON DELETE CASCADE, " +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE)");
            stmt.execute("CREATE TABLE IF NOT EXISTS journals (" +
                    "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
                    "user_id INT NOT NULL, " +
                    "title VARCHAR(255) NOT NULL, " +
                    "body TEXT NOT NULL, " +
                    "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE)");
        }
    }

    @AfterAll
    static void tearDownPool() {
        DBUtil.shutdown();
        System.clearProperty("rooted.db.url");
        System.clearProperty("rooted.db.driver");
        System.clearProperty("rooted.db.user");
        System.clearProperty("rooted.db.password");
    }

    @BeforeEach
    void resetTables() throws SQLException {
        try (Connection conn = DBUtil.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM posts");
            stmt.execute("DELETE FROM threads");
            stmt.execute("DELETE FROM journals");
            stmt.execute("DELETE FROM forums");
            stmt.execute("DELETE FROM users");
            stmt.execute("INSERT INTO forums (name, slug, description) VALUES ('The Potting Shed', 'potting-shed', 'Tips')");
        }

        DataSource ds = DBUtil.getDataSource();
        authService = new AuthServiceImpl(ds, new UserDAO(ds));
        forumService = new ForumServiceImpl(ds, new ForumDAO(ds), new ForumThreadDAO(ds), new PostDAO(ds));
        journalService = new JournalServiceImpl(ds, new JournalDAO(ds));
        profileService = new ProfileServiceImpl(ds, new UserDAO(ds), new ForumThreadDAO(ds), new JournalDAO(ds));
    }

    @Test
    void pooledDataSourceIsConfigured() {
        DataSource ds = DBUtil.getDataSource();
        assertInstanceOf(HikariDataSource.class, ds);
        assertFalse(((HikariDataSource) ds).isClosed());
    }

    @Test
    void authServiceRegistersAndAuthenticatesUser() {
        User created = authService.register("gardener_1", "g1@rooted.garden", "secret12", "secret12", "Herb grower");
        assertTrue(created.getId() > 0);

        User byUsername = authService.authenticate("gardener_1", "secret12");
        assertEquals(created.getId(), byUsername.getId());

        User byEmail = authService.authenticate("g1@rooted.garden", "secret12");
        assertEquals("gardener_1", byEmail.getUsername());

        assertThrows(AuthenticationException.class, () -> authService.authenticate("gardener_1", "wrongpass"));
        assertThrows(ValidationException.class, () -> authService.register("gardener_1", "other@rooted.garden", "secret12", "secret12", ""));
    }

    @Test
    void createThreadWithInitialPostCommitsAtomically() {
        User user = authService.register("sage_user", "sage@rooted.garden", "secret12", "secret12", "");
        int forumId = forumService.getAllForums().get(0).getId();

        ForumThread thread = forumService.createThreadWithInitialPost(
                forumId, user.getId(), "Best soil for basil", "Use well-draining potting mix with compost.");

        assertTrue(thread.getId() > 0);
        List<Post> posts = forumService.getPostsByThreadId(thread.getId());
        assertEquals(1, posts.size());
        assertEquals("Use well-draining potting mix with compost.", posts.get(0).getBody());

        // Polymorphism check across BaseEntity and AuthoredContent
        BaseEntity entityRef = thread;
        AuthoredContent authoredRef = posts.get(0);
        assertEquals("ForumThread", entityRef.getEntityType());
        assertEquals("Post", authoredRef.getEntityType());
        assertFalse(authoredRef.getSummary().isEmpty());
    }

    @Test
    void createThreadRollsBackWhenInitialPostFails() {
        User user = authService.register("rollback_user", "rb@rooted.garden", "secret12", "secret12", "");
        int forumId = forumService.getAllForums().get(0).getId();

        DataSource ds = DBUtil.getDataSource();
        PostDAO failingPostDAO = new PostDAO(ds) {
            @Override
            public boolean save(Connection conn, Post post) throws SQLException {
                throw new SQLException("Simulated post insert failure");
            }
        };
        ForumService transactionalForumService =
                new ForumServiceImpl(ds, new ForumDAO(ds), new ForumThreadDAO(ds), failingPostDAO);

        assertThrows(DataAccessException.class, () ->
                transactionalForumService.createThreadWithInitialPost(
                        forumId, user.getId(), "Should roll back", "Initial post body that triggers rollback"));

        // Verify the thread insert was rolled back completely
        assertTrue(forumService.getThreadsByForumId(forumId).isEmpty());
    }

    @Test
    void journalAndProfileServicesWorkEndToEnd() {
        User user = authService.register("fern_user", "fern2@rooted.garden", "secret12", "secret12", "Initial bio");
        Journal journal = journalService.createJournal(user.getId(), "Spring Planting", "Planted mint and rosemary today.");
        assertTrue(journal.getId() > 0);
        assertEquals("Journal", journal.getEntityType());

        profileService.updateBio(user.getId(), "Updated balcony garden bio");
        User reloaded = profileService.findById(user.getId()).orElseThrow();
        assertEquals("Updated balcony garden bio", reloaded.getBio());
        assertEquals(1, profileService.getMemberJournals(user.getId()).size());
    }
}
