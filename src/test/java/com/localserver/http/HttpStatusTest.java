package com.localserver.http;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HttpStatusTest {

    @Test
    void normalizeKeepsKnownErrorCodes() {
        assertEquals(400, HttpStatus.normalize(400));
        assertEquals(403, HttpStatus.normalize(403));
        assertEquals(404, HttpStatus.normalize(404));
        assertEquals(405, HttpStatus.normalize(405));
        assertEquals(413, HttpStatus.normalize(413));
    }

    @Test
    void normalizeMapsUnknownCodesTo500() {
        assertEquals(500, HttpStatus.normalize(200));
        assertEquals(500, HttpStatus.normalize(301));
        assertEquals(500, HttpStatus.normalize(418));
        assertEquals(500, HttpStatus.normalize(500));
    }

    @Test
    void reasonReturnsStandardPhrases() {
        assertEquals("Bad Request", HttpStatus.reason(400));
        assertEquals("Forbidden", HttpStatus.reason(403));
        assertEquals("Not Found", HttpStatus.reason(404));
        assertEquals("Method Not Allowed", HttpStatus.reason(405));
        assertEquals("Payload Too Large", HttpStatus.reason(413));
    }

    @Test
    void reasonFallsBackToInternalServerError() {
        assertEquals("Internal Server Error", HttpStatus.reason(200));
        assertEquals("Internal Server Error", HttpStatus.reason(500));
        assertEquals("Internal Server Error", HttpStatus.reason(999));
    }
}