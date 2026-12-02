package com.localserver.http;

import com.localserver.config.ServerConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ErrorPagesTest {

    @TempDir
    Path tempDir;

    @Test
    void buildsDefaultPageForKnownCode() {
        HttpResponse response = ErrorPages.get(404);

        assertEquals("404 Not Found", response.status);
        assertEquals("text/html; charset=UTF-8", response.contentType);

        String body = new String(response.body, StandardCharsets.UTF_8);
        assertTrue(body.contains("404"));
        assertTrue(body.contains("Not Found"));
        assertTrue(body.contains("LocalServer"));
    }

    @Test
    void normalizesUnknownCodeTo500() {
        HttpResponse response = ErrorPages.get(418);

        assertEquals("500 Internal Server Error", response.status);
    }

    @Test
    void usesConfiguredCustomErrorPage() throws Exception {
        Path custom = Files.writeString(tempDir.resolve("404.html"), "<h1>custom not found</h1>");

        ServerConfig server = new ServerConfig();
        server.baseDir = tempDir;
        server.errorPages.put(404, "404.html");

        HttpResponse response = ErrorPages.get(404, server);

        assertEquals("404 Not Found", response.status);
        assertEquals("text/html; charset=UTF-8", response.contentType);
        assertEquals("<h1>custom not found</h1>", new String(response.body, StandardCharsets.UTF_8));
    }

    @Test
    void fallsBackToDefaultWhenCustomPageMissing() {
        ServerConfig server = new ServerConfig();
        server.baseDir = tempDir;
        server.errorPages.put(404, "does-not-exist.html");

        HttpResponse response = ErrorPages.get(404, server);

        assertEquals("404 Not Found", response.status);
        String body = new String(response.body, StandardCharsets.UTF_8);
        assertTrue(body.contains("Not Found"));
    }

    @Test
    void fallsBackToDefaultWhenNoCustomPageConfigured() {
        ServerConfig server = new ServerConfig();
        server.baseDir = tempDir;

        HttpResponse response = ErrorPages.get(500, server);

        assertEquals("500 Internal Server Error", response.status);
    }
}