package com.localserver.constants;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ConstantsTest {

    @Test
    void httpConstantsAreConsistent() {
        assertEquals("\r\n", Constants.Http.CRLF);
        assertEquals("HTTP/1.1", Constants.Http.VERSION_1_1);
        assertEquals("HTTP/1.0", Constants.Http.VERSION_1_0);
        assertEquals("LocalServer", Constants.Http.SERVER);
        assertEquals("Content-Type", Constants.Http.HEADER_CONTENT_TYPE);
        assertEquals("multipart/form-data", Constants.Http.CONTENT_TYPE_MULTIPART_FORM_DATA);
    }

    @Test
    void crlfByteArraysHaveExpectedLength() {
        assertEquals(2, Constants.Http.CRLF_BYTES.length);
        assertEquals(4, Constants.Http.CRLFCRLF_BYTES.length);
        assertEquals('\r', Constants.Http.CRLF_BYTES[0]);
        assertEquals('\n', Constants.Http.CRLF_BYTES[1]);
    }

    @Test
    void statusCodesMatchStandardHttpValues() {
        assertEquals(400, Constants.Status.BAD_REQUEST);
        assertEquals(403, Constants.Status.FORBIDDEN);
        assertEquals(404, Constants.Status.NOT_FOUND);
        assertEquals(405, Constants.Status.METHOD_NOT_ALLOWED);
        assertEquals(413, Constants.Status.PAYLOAD_TOO_LARGE);
        assertEquals(500, Constants.Status.INTERNAL_SERVER_ERROR);
    }

    @Test
    void identifiesRedirectCodes() {
        for (int code : new int[] { 301, 302, 303, 307, 308 }) {
            assertTrue(Constants.Status.isRedirect(code), "expected redirect: " + code);
        }
        for (int code : new int[] { 200, 400, 404, 500 }) {
            assertFalse(Constants.Status.isRedirect(code), "expected non-redirect: " + code);
        }
    }

    @Test
    void reasonForKnownRedirectCodes() {
        assertEquals("Moved Permanently", Constants.Status.reasonFor(301));
        assertEquals("Found", Constants.Status.reasonFor(302));
        assertEquals("See Other", Constants.Status.reasonFor(303));
        assertEquals("Temporary Redirect", Constants.Status.reasonFor(307));
        assertEquals("Permanent Redirect", Constants.Status.reasonFor(308));
    }

    @Test
    void reasonForUnknownCodeFallsBackToMovedPermanently() {
        assertEquals("Moved Permanently", Constants.Status.reasonFor(999));
    }

    @Test
    void redirectCodesSetContainsExpectedValues() {
        assertEquals(Set.of(301L, 302L, 303L, 307L, 308L), Constants.Status.REDIRECT_CODES);
    }

    @Test
    void supportedErrorCodesContainsAllHandledStatuses() {
        assertEquals(
                Set.of(400, 403, 404, 405, 413, 500),
                Constants.Status.SUPPORTED_ERROR_CODES);
    }

    @Test
    void serverDefaultsAreSane() {
        assertEquals("0.0.0.0", Constants.Server.DEFAULT_HOST);
        assertEquals(1, Constants.Server.DEFAULT_PORT_MIN);
        assertEquals(65535, Constants.Server.DEFAULT_PORT_MAX);
        assertEquals(1024L * 1024L, Constants.Server.DEFAULT_CLIENT_MAX_BODY_SIZE);
        assertTrue(Constants.Server.MAX_HEADER_SIZE > 0);
        assertTrue(Constants.Server.IDLE_TIMEOUT_MS > 0);
    }

    @Test
    void configKeysAreDefined() {
        assertEquals("servers", Constants.Config.KEY_SERVERS);
        assertEquals("baseDir", Constants.Config.KEY_BASE_DIR);
        assertEquals("ports", Constants.Config.KEY_PORTS);
        assertEquals("routes", Constants.Config.KEY_ROUTES);
        assertEquals(Set.of("GET", "POST", "DELETE"), Constants.Config.ALLOWED_METHODS);
        assertEquals("GET", Constants.Config.DEFAULT_METHOD);
    }

    @Test
    void mimeTypesMapContainsCommonTypes() {
        assertEquals("text/html; charset=UTF-8", Constants.Mime.TYPES.get("html"));
        assertEquals("application/json; charset=UTF-8", Constants.Mime.TYPES.get("json"));
        assertEquals("image/png", Constants.Mime.TYPES.get("png"));
        assertEquals("application/octet-stream", Constants.Mime.DEFAULT);
    }

    @Test
    void cliConstantsAreDefined() {
        assertEquals("config/server.json", Constants.Cli.DEFAULT_CONFIG);
        assertEquals("start", Constants.Cli.DEFAULT_COMMAND);
        assertEquals(Set.of("start", "stop", "status"), Constants.Cli.COMMANDS);
    }

    @Test
    void cgiAndMultipartConstantsAreDefined() {
        assertEquals("REQUEST_METHOD", Constants.Cgi.ENV_REQUEST_METHOD);
        assertEquals("200", Constants.Cgi.REDIRECT_STATUS_VALUE);
        assertEquals("boundary=", Constants.Multipart.BOUNDARY_PREFIX);
        assertTrue(Constants.Multipart.MAX_PARTS > 0);
    }
}