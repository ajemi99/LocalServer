package com.localserver.server;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EndpointTest {

    @Test
    void exposesAddressAndPort() {
        Endpoint endpoint = new Endpoint("127.0.0.1", 8080);

        assertEquals("127.0.0.1", endpoint.address());
        assertEquals(8080, endpoint.port());
    }

    @Test
    void equalEndpointsShareValueSemantics() {
        Endpoint a = new Endpoint("0.0.0.0", 80);
        Endpoint b = new Endpoint("0.0.0.0", 80);
        Endpoint c = new Endpoint("0.0.0.0", 81);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
    }

    @Test
    void toStringContainsAddressAndPort() {
        Endpoint endpoint = new Endpoint("127.0.0.1", 9090);
        String text = endpoint.toString();

        assertTrue(text.contains("127.0.0.1"));
        assertTrue(text.contains("9090"));
    }
}