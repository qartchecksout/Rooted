package com.rooted;

import com.rooted.util.CsrfUtil;
import com.rooted.util.RedirectUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SecurityUtilsTest {

    @Test
    void redirectUtilAllowsSafeApplicationLocalPaths() {
        assertEquals(Optional.of("/"), RedirectUtil.resolveSafeRedirect("/"));
        assertEquals(Optional.of("/home"), RedirectUtil.resolveSafeRedirect("/home"));
        assertEquals(Optional.of("/threads?id=42"), RedirectUtil.resolveSafeRedirect("/threads?id=42"));
        assertEquals(Optional.of("/threads/new?forumId=1"), RedirectUtil.resolveSafeRedirect("/threads/new?forumId=1"));
        assertEquals(Optional.of("/journals/new"), RedirectUtil.resolveSafeRedirect("/journals/new"));
        assertEquals(Optional.of("/profile/edit"), RedirectUtil.resolveSafeRedirect("/profile/edit"));
    }

    @Test
    void redirectUtilRejectsOpenRedirectsAndUnsafePaths() {
        assertTrue(RedirectUtil.resolveSafeRedirect(null).isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("").isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("//evil.com").isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("///evil.com").isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("/\\evil.com").isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("https://evil.com/phish").isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("http://localhost:8080/rooted/").isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("javascript:alert(1)").isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("/threads?id=1\r\nSet-Cookie: a=b").isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("/threads/../logout").isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("/logout").isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("/login").isEmpty());
        assertTrue(RedirectUtil.resolveSafeRedirect("/unknown-external-ish").isEmpty());
    }

    @Test
    void csrfUtilGeneratesRotatesAndValidatesTokens() {
        HttpSession session = fakeSession();
        String token1 = CsrfUtil.getOrCreateToken(session);
        assertNotNull(token1);
        assertFalse(token1.isBlank());
        assertEquals(token1, CsrfUtil.getOrCreateToken(session));

        assertTrue(CsrfUtil.isValid(fakeRequest(session, token1, null)));
        assertTrue(CsrfUtil.isValid(fakeRequest(session, null, token1)));
        assertFalse(CsrfUtil.isValid(fakeRequest(session, "wrong-token", null)));
        assertFalse(CsrfUtil.isValid(fakeRequest(session, null, null)));
        assertFalse(CsrfUtil.isValid(fakeRequest(null, token1, null)));

        String rotated = CsrfUtil.rotateToken(session);
        assertNotEquals(token1, rotated);
        assertFalse(CsrfUtil.isValid(fakeRequest(session, token1, null)));
        assertTrue(CsrfUtil.isValid(fakeRequest(session, rotated, null)));
    }

    private static HttpSession fakeSession() {
        Map<String, Object> attrs = new HashMap<>();
        return (HttpSession) Proxy.newProxyInstance(
                SecurityUtilsTest.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getAttribute" -> attrs.get(args[0]);
                    case "setAttribute" -> {
                        attrs.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "removeAttribute" -> {
                        attrs.remove(args[0]);
                        yield null;
                    }
                    default -> null;
                }
        );
    }

    private static HttpServletRequest fakeRequest(HttpSession session, String paramToken, String headerToken) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                SecurityUtilsTest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getSession" -> session;
                    case "getParameter" -> CsrfUtil.PARAM_NAME.equals(args[0]) ? paramToken : null;
                    case "getHeader" -> CsrfUtil.HEADER_NAME.equals(args[0]) ? headerToken : null;
                    default -> null;
                }
        );
    }
}
