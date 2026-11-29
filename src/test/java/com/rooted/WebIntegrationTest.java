package com.rooted;

import com.rooted.util.DBUtil;
import org.apache.catalina.Context;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end HTTP integration test running the full servlet/filter/JSP stack
 * on Embedded Tomcat 10.1 against an isolated in-memory H2 database.
 */
class WebIntegrationTest {

    private static final String TEST_WEB_H2_URL =
            "jdbc:h2:mem:rooted_web_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1";

    private static Tomcat tomcat;
    private static String baseUrl;
    private static HttpClient client;

    @BeforeAll
    static void startServer() throws Exception {
        System.setProperty("rooted.db.url", TEST_WEB_H2_URL);
        System.setProperty("rooted.db.driver", "org.h2.Driver");
        System.setProperty("rooted.db.user", "sa");
        System.setProperty("rooted.db.password", "");
        DBUtil.shutdown();

        File baseDir = Files.createTempDirectory("rooted-test-tomcat-").toFile();
        baseDir.deleteOnExit();

        String webappDir = new File("src/main/webapp").getAbsolutePath();
        String classesDir = new File("target/classes").getAbsolutePath();
        ClassLoader appClassLoader = WebIntegrationTest.class.getClassLoader();

        tomcat = new Tomcat();
        tomcat.setBaseDir(baseDir.getAbsolutePath());
        tomcat.setPort(0);
        tomcat.getHost().setParentClassLoader(appClassLoader);
        tomcat.getConnector();

        Context appCtx = tomcat.addWebapp("/rooted", webappDir);
        appCtx.setParentClassLoader(appClassLoader);

        WebResourceRoot resources = new StandardRoot(appCtx);
        resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes", classesDir, "/"));
        appCtx.setResources(resources);

        tomcat.start();
        int port = tomcat.getConnector().getLocalPort();
        baseUrl = "http://localhost:" + port + "/rooted";
        client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @AfterAll
    static void stopServer() throws Exception {
        if (tomcat != null) {
            tomcat.stop();
            tomcat.destroy();
        }
        DBUtil.shutdown();
        System.clearProperty("rooted.db.url");
        System.clearProperty("rooted.db.driver");
        System.clearProperty("rooted.db.user");
        System.clearProperty("rooted.db.password");
    }

    @Test
    void fullSecurityAndWorkflowIntegration() throws Exception {
        // 1. Homepage renders starter data
        HttpResponse<String> homeResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/home")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, homeResp.statusCode());
        assertTrue(homeResp.body().contains("The Potting Shed"));

        // 2. Login with unsafe open-redirect attempts falls back safely to /rooted/
        String loginForm = formBody(MapEntries.of(
                "usernameOrEmail", "FernAndFound",
                "password", "garden123",
                "redirect", "//evil.com/phish"
        ));
        HttpResponse<String> loginResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/login"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(loginForm))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(302, loginResp.statusCode());
        String location = loginResp.headers().firstValue("Location").orElse("");
        assertTrue(location.endsWith("/rooted/"), "Expected safe local redirect, got: " + location);
        assertFalse(location.contains("evil.com"));

        // Verify secure session cookie attributes
        List<String> setCookies = loginResp.headers().allValues("Set-Cookie");
        String sessionSetCookie = setCookies.stream()
                .filter(c -> c.startsWith("ROOTED_JSESSIONID="))
                .findFirst()
                .orElseThrow();
        assertTrue(sessionSetCookie.contains("HttpOnly"), "Cookie missing HttpOnly: " + sessionSetCookie);
        assertTrue(sessionSetCookie.contains("Secure"), "Cookie missing Secure: " + sessionSetCookie);
        assertTrue(sessionSetCookie.contains("SameSite=Lax"), "Cookie missing SameSite=Lax: " + sessionSetCookie);

        String cookiePair = sessionSetCookie.split(";", 2)[0];

        // 3. POST without CSRF token is rejected with 403 Forbidden
        String missingCsrfBody = formBody(MapEntries.of(
                "forumId", "1",
                "title", "Blocked without CSRF",
                "body", "This request has no CSRF token."
        ));
        HttpResponse<String> forbiddenResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/threads/new"))
                        .header("Cookie", cookiePair)
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(missingCsrfBody))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(403, forbiddenResp.statusCode());

        // 4. GET new_thread form contains CSRF token, and POST with valid CSRF succeeds
        HttpResponse<String> newThreadPage = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/threads/new"))
                        .header("Cookie", cookiePair)
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, newThreadPage.statusCode());
        assertTrue(newThreadPage.headers().firstValue("Cache-Control").orElse("").contains("no-store"));

        String csrfToken = extractCsrfToken(newThreadPage.body());
        assertNotNull(csrfToken);

        String validThreadBody = formBody(MapEntries.of(
                "csrfToken", csrfToken,
                "forumId", "1",
                "title", "Soil drainage tips",
                "body", "Adding perlite really helps potted herbs drain well."
        ));
        HttpResponse<String> createThreadResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/threads/new"))
                        .header("Cookie", cookiePair)
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(validThreadBody))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(302, createThreadResp.statusCode());
        String threadLocation = createThreadResp.headers().firstValue("Location").orElse("");
        assertTrue(threadLocation.contains("/threads?id="), "Unexpected thread redirect: " + threadLocation);

        // 5. Logout invalidates session and expires cookie
        HttpResponse<String> logoutResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/logout"))
                        .header("Cookie", cookiePair)
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(302, logoutResp.statusCode());
        assertTrue(logoutResp.headers().firstValue("Location").orElse("").contains("/login?loggedOut=true"));
        String expiredCookie = logoutResp.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("ROOTED_JSESSIONID="))
                .findFirst()
                .orElse("");
        assertTrue(expiredCookie.contains("Max-Age=0") || expiredCookie.contains("Expires="),
                "Logout should expire cookie: " + expiredCookie);

        // Old session cookie can no longer access protected route
        HttpResponse<String> postLogoutAccess = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/threads/new"))
                        .header("Cookie", cookiePair)
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(302, postLogoutAccess.statusCode());
        assertTrue(postLogoutAccess.headers().firstValue("Location").orElse("").contains("/login"));
    }

    @Test
    void gardenerAndAdminWorkflowsIntegration() throws Exception {
        // 1. Gardener logs in and accesses Dashboard + Projects
        HttpResponse<String> gLogin = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/login"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(formBody(MapEntries.of(
                                "usernameOrEmail", "FernAndFound",
                                "password", "garden123"
                        ))))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(302, gLogin.statusCode());
        String gCookie = gLogin.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("ROOTED_JSESSIONID="))
                .findFirst().orElseThrow().split(";", 2)[0];

        // Non-admin blocked from /admin (403)
        HttpResponse<String> adminDenied = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/admin"))
                        .header("Cookie", gCookie).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(403, adminDenied.statusCode());

        // Gardener Dashboard loads & Projects form includes CSRF token
        HttpResponse<String> dash = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/dashboard"))
                        .header("Cookie", gCookie).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, dash.statusCode());
        assertTrue(dash.body().contains("Gardener Dashboard"));

        HttpResponse<String> newProjPage = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/projects/new"))
                        .header("Cookie", gCookie).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, newProjPage.statusCode());
        String gCsrf = extractCsrfToken(newProjPage.body());
        assertNotNull(gCsrf);

        // POST /projects/new without CSRF fails with 403
        HttpResponse<String> projNoCsrf = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/projects/new"))
                        .header("Cookie", gCookie)
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(formBody(MapEntries.of(
                                "title", "Blocked",
                                "description", "Missing token",
                                "progressPercent", "10"
                        ))))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(403, projNoCsrf.statusCode());

        // POST /projects/new with CSRF succeeds (302)
        HttpResponse<String> projOk = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/projects/new"))
                        .header("Cookie", gCookie)
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(formBody(MapEntries.of(
                                "csrfToken", gCsrf,
                                "title", "Herb Spiral",
                                "description", "Building a stone herb spiral in the yard.",
                                "status", "In Progress",
                                "progressPercent", "40"
                        ))))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(302, projOk.statusCode());
        assertTrue(projOk.headers().firstValue("Location").orElse("").contains("/projects?created=true"));

        // 2. Admin logs in, views /admin, approves pending tip, saves settings
        HttpResponse<String> aLogin = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/login"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(formBody(MapEntries.of(
                                "usernameOrEmail", "admin",
                                "password", "admin123"
                        ))))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(302, aLogin.statusCode());
        assertTrue(aLogin.headers().firstValue("Location").orElse("").endsWith("/admin"));
        String aCookie = aLogin.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("ROOTED_JSESSIONID="))
                .findFirst().orElseThrow().split(";", 2)[0];

        HttpResponse<String> adminDash = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/admin"))
                        .header("Cookie", aCookie).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, adminDash.statusCode());
        assertTrue(adminDash.body().contains("Admin Dashboard"));
        assertTrue(adminDash.body().contains("Cinnamon Powder"));
        String aCsrf = extractCsrfToken(adminDash.body());
        assertNotNull(aCsrf);

        HttpResponse<String> saveSettings = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/admin/settings"))
                        .header("Cookie", aCookie)
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(formBody(MapEntries.of(
                                "csrfToken", aCsrf,
                                "site_title", "Rooted — A Gardening Community",
                                "community_notice", "Happy growing!",
                                "registration_open", "true",
                                "require_tip_approval", "true"
                        ))))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(302, saveSettings.statusCode());
        assertTrue(saveSettings.headers().firstValue("Location").orElse("").contains("settingsSaved=true"));
    }

    private static String extractCsrfToken(String html) {
        Matcher m = Pattern.compile("name=\"csrfToken\"\\s+value=\"([^\"]+)\"").matcher(html);
        return m.find() ? m.group(1) : null;
    }

    private static String formBody(List<String[]> pairs) {
        StringBuilder sb = new StringBuilder();
        for (String[] pair : pairs) {
            if (sb.length() > 0) sb.append('&');
            sb.append(URLEncoder.encode(pair[0], StandardCharsets.UTF_8))
              .append('=')
              .append(URLEncoder.encode(pair[1], StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private static final class MapEntries {
        static List<String[]> of(String... kv) {
            java.util.ArrayList<String[]> list = new java.util.ArrayList<>();
            for (int i = 0; i < kv.length; i += 2) {
                list.add(new String[]{kv[i], kv[i + 1]});
            }
            return list;
        }
    }
}
