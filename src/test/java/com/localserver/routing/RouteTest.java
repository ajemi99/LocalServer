package com.localserver.routing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RouteTest {

    @Test
    void prefixStripsTrailingSlashExceptRoot() {
        assertEquals("/", Route.prefix("/"));
        assertEquals("/api", Route.prefix("/api/"));
        assertEquals("/api", Route.prefix("/api"));
        assertEquals("/a/b", Route.prefix("/a/b/"));
    }

    @Test
    void rootRouteMatchesEverything() {
        assertTrue(Route.matches("/anything", "/"));
        assertTrue(Route.matches("/", "/"));
        assertTrue(Route.matches("/deep/path", "/"));
    }

    @Test
    void matchesExactAndSubPaths() {
        assertTrue(Route.matches("/api", "/api"));
        assertTrue(Route.matches("/api/", "/api"));
        assertTrue(Route.matches("/api/users", "/api"));
        assertTrue(Route.matches("/api/users/1", "/api/"));
    }

    @Test
    void doesNotMatchPartialSegment() {
        assertFalse(Route.matches("/apix", "/api"));
        assertFalse(Route.matches("/other", "/api"));
    }

    @Test
    void relativeReturnsPathBelowPrefix() {
        assertEquals("users", Route.relative("/api/users", "/api"));
        assertEquals("a/b", Route.relative("/api/a/b", "/api"));
        assertEquals("", Route.relative("/api", "/api"));
        assertEquals("", Route.relative("/api/", "/api"));
    }

    @Test
    void relativeKeepsWholePathForRootRoute() {
        assertEquals("a/b", Route.relative("/a/b", "/"));
        assertEquals("", Route.relative("/", "/"));
    }
}