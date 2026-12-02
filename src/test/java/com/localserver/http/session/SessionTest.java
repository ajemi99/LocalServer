package com.localserver.http.session;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class SessionTest {

    @Test
    void newSessionIsNewWithTimestamps() {
        Session session = new Session("abc");

        assertEquals("abc", session.getId());
        assertTrue(session.isNew());
        assertNotNull(session.getCreatedAt());
        assertEquals(session.getCreatedAt(), session.getLastAccessedAt());
        assertTrue(session.getAttributes().isEmpty());
        assertFalse(session.isInvalidated());
    }

    @Test
    void setsAndGetsAttributes() {
        Session session = new Session("abc");
        session.setAttribute("name", "value");
        session.setAttribute("count", 5);

        assertEquals("value", session.getAttribute("name"));
        assertEquals(5, session.getAttribute("count"));
    }

    @Test
    void settingNullRemovesAttribute() {
        Session session = new Session("abc");
        session.setAttribute("name", "value");
        session.setAttribute("name", null);

        assertNull(session.getAttribute("name"));
    }

    @Test
    void removesAttribute() {
        Session session = new Session("abc");
        session.setAttribute("name", "value");
        session.removeAttribute("name");

        assertNull(session.getAttribute("name"));
    }

    @Test
    void invalidatingClearsAttributesAndBlocksAccess() {
        Session session = new Session("abc");
        session.setAttribute("name", "value");

        session.invalidate();

        assertTrue(session.isInvalidated());
        assertTrue(session.getAttributes().isEmpty());
        assertThrows(IllegalStateException.class, () -> session.getAttribute("name"));
        assertThrows(IllegalStateException.class, () -> session.setAttribute("x", 1));
    }

    @Test
    void updatesLastAccessedAt() {
        Session session = new Session("abc");
        Instant later = session.getCreatedAt().plusSeconds(60);
        session.setLastAccessedAt(later);

        assertEquals(later, session.getLastAccessedAt());
    }

    @Test
    void isExpiredReturnsFalseWhenIntervalNotPositive() {
        Session session = new Session("abc");
        session.setLastAccessedAt(Instant.now().minusSeconds(10_000));

        assertFalse(session.isExpired(0));
        assertFalse(session.isExpired(-5));
    }

    @Test
    void isExpiredDetectsStaleSession() {
        Session session = new Session("abc");
        session.setLastAccessedAt(Instant.now().minusSeconds(120));

        assertTrue(session.isExpired(60));
        assertFalse(session.isExpired(3600));
    }

    @Test
    void setNotNewClearsNewFlag() {
        Session session = new Session("abc");
        assertTrue(session.isNew());
        session.setNotNew();
        assertFalse(session.isNew());
    }
}