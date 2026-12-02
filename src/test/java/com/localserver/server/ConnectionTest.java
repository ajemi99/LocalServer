package com.localserver.server;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ConnectionTest {

    @Test
    void newConnectionHasEmptyState() {
        Connection connection = new Connection();

        assertEquals(0, connection.length);
        assertEquals(-1, connection.headerEnd);
        assertNull(connection.pending);
        assertEquals(0, connection.contentLength);
        assertNull(connection.decoder);
        assertFalse(connection.closeAfterWrite);
        assertEquals(Connection.INITIAL_SIZE, connection.data.length);
    }

    @Test
    void appendCopiesBytesAndUpdatesLength() {
        Connection connection = new Connection();
        connection.append(ByteBuffer.wrap("hello".getBytes(StandardCharsets.UTF_8)));

        assertEquals(5, connection.length);
        assertEquals("hello", new String(connection.data, 0, connection.length, StandardCharsets.UTF_8));
    }

    @Test
    void appendGrowsBufferWhenNeeded() {
        Connection connection = new Connection();
        byte[] big = new byte[Connection.INITIAL_SIZE * 3];
        connection.append(ByteBuffer.wrap(big));

        assertEquals(big.length, connection.length);
        assertTrue(connection.data.length >= big.length);
    }

    @Test
    void appendRequestBytesMovesBufferIntoData() {
        Connection connection = new Connection();
        connection.requestBuffer.put("abc".getBytes(StandardCharsets.UTF_8));

        connection.appendRequestBytes();

        assertEquals(3, connection.length);
        assertEquals(0, connection.requestBuffer.position());
        assertEquals("abc", new String(connection.data, 0, connection.length, StandardCharsets.UTF_8));
    }

    @Test
    void resetClearsState() {
        Connection connection = new Connection();
        connection.length = 10;
        connection.headerEnd = 4;
        connection.contentLength = 6;
        connection.decoder = new com.localserver.http.ChunkedDecoder(0, 1024);
        connection.pending = new com.localserver.http.HttpRequest();

        connection.reset();

        assertEquals(0, connection.length);
        assertEquals(-1, connection.headerEnd);
        assertEquals(0, connection.contentLength);
        assertNull(connection.decoder);
        assertNull(connection.pending);
    }

    @Test
    void resetShrinksLargeBuffer() {
        Connection connection = new Connection();
        connection.data = new byte[Connection.SHRINK_ABOVE + 4096];

        connection.reset();

        assertEquals(Connection.INITIAL_SIZE, connection.data.length);
    }

    @Test
    void touchUpdatesLastActivity() {
        Connection connection = new Connection();
        long before = connection.lastActivity;
        connection.lastActivity = 0;

        connection.touch();

        assertTrue(connection.lastActivity >= before);
    }

    @Test
    void isIdleDetectsStaleConnection() {
        Connection connection = new Connection();
        long now = System.currentTimeMillis();

        connection.lastActivity = now;
        assertFalse(connection.isIdle(now));

        connection.lastActivity = now - com.localserver.constants.Constants.Server.IDLE_TIMEOUT_MS - 1;
        assertTrue(connection.isIdle(now));
    }

    @Test
    void prepareResponseWrapsBytesAndClosesAfterWrite() {
        Connection connection = new Connection();
        byte[] response = "HTTP/1.1 200 OK\r\n\r\n".getBytes(StandardCharsets.UTF_8);

        connection.prepareResponse(response);

        assertTrue(connection.closeAfterWrite);
        assertNotNull(connection.responseBuffer);
        assertEquals(response.length, connection.responseBuffer.remaining());
    }
}