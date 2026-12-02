package com.localserver.http;

import com.localserver.http.session.Session;
import com.localserver.http.session.SessionManager;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HttpRequestTest {

    @Test
    void defaultsToEmptyBodyAndNullFields() {
        HttpRequest request = new HttpRequest();

        assertNotNull(request.body);
        assertEquals(0, request.body.length);
        assertNull(request.method);
        assertNull(request.path);
        assertNull(request.version);
        assertNull(request.headers);
        assertNull(request.cookies);
        assertNull(request.session);
        assertNull(request.clientChannel);
    }

    @Test
    void fieldsAreMutable() {
        HttpRequest request = new HttpRequest();
        request.method = "GET";
        request.path = "/index.html";
        request.version = "HTTP/1.1";
        request.headers = Map.of("Host", "localhost");
        request.body = new byte[] { 1, 2, 3 };

        assertEquals("GET", request.method);
        assertEquals("/index.html", request.path);
        assertEquals("HTTP/1.1", request.version);
        assertEquals("localhost", request.headers.get("Host"));
        assertEquals(3, request.body.length);
    }

    @Test
    void canHoldSessionAndCookies() {
        HttpRequest request = new HttpRequest();
        request.cookies = Map.of("a", new Cookie("a", "b"));
        Session session = new SessionManager().createSession();
        request.session = session;

        assertNotNull(request.cookies.get("a"));
        assertEquals(session.getId(), request.session.getId());
    }
}