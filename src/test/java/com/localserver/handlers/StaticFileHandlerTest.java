package com.localserver.handlers;

import com.localserver.config.RouteConfig;
import com.localserver.config.ServerConfig;
import com.localserver.http.HttpRequest;
import com.localserver.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StaticFileHandlerTest {

    @TempDir
    Path tempDir;

    private ServerConfig serverWithRoot(Path root) {
        ServerConfig server = new ServerConfig();
        server.baseDir = tempDir;
        RouteConfig route = new RouteConfig();
        route.path = "/";
        route.methods.add("GET");
        route.root = tempDir.relativize(root).toString();
        server.routes.add(route);
        return server;
    }

    private RouteConfig routeOf(ServerConfig server) {
        return server.routes.get(0);
    }

    private HttpRequest get(String path) {
        HttpRequest request = new HttpRequest();
        request.method = "GET";
        request.path = path;
        request.version = "HTTP/1.1";
        request.headers = new HashMap<>(Map.of("Host", "localhost"));
        return request;
    }

    @Test
    void servesIndexFileForDirectoryRoot() throws Exception {
        Path web = Files.createDirectories(tempDir.resolve("www"));
        Files.writeString(web.resolve("index.html"), "hello index");

        ServerConfig server = serverWithRoot(web);
        RouteConfig route = routeOf(server);
        route.index = "index.html";
        HttpResponse response = StaticFileHandler.handle(
                get("/"), "/", "/", null, "", route, server);
    }

    @Test
    void servesSpecificFileWithMimeType() throws Exception {
        Path web = Files.createDirectories(tempDir.resolve("www"));
        Files.writeString(web.resolve("a.txt"), "plain content");

        ServerConfig server = serverWithRoot(web);
        HttpResponse response = StaticFileHandler.handle(
                get("/a.txt"), "/a.txt", "/a.txt", null, "a.txt", routeOf(server), server);

        assertEquals("200 OK", response.status);
        assertEquals("text/plain; charset=UTF-8", response.contentType);
        assertEquals("plain content", new String(response.body, StandardCharsets.UTF_8));
    }

    @Test
    void returns404ForMissingFile() throws Exception {
        Path web = Files.createDirectories(tempDir.resolve("www"));

        ServerConfig server = serverWithRoot(web);
        HttpResponse response = StaticFileHandler.handle(
                get("/missing.txt"), "/missing.txt", "/missing.txt", null, "missing.txt", routeOf(server), server);

        assertEquals("404 Not Found", response.status);
    }

    @Test
    void blocksPathTraversal() throws Exception {
        Path web = Files.createDirectories(tempDir.resolve("www"));
        Files.writeString(tempDir.resolve("secret.txt"), "secret");

        ServerConfig server = serverWithRoot(web);
        HttpResponse response = StaticFileHandler.handle(
                get("/../secret.txt"), "/../secret.txt", "/../secret.txt", null, "../secret.txt", routeOf(server), server);

        assertEquals("403 Forbidden", response.status);
    }

    @Test
    void listsDirectoryWhenEnabled() throws Exception {
        Path web = Files.createDirectories(tempDir.resolve("www"));
        Files.writeString(web.resolve("one.txt"), "1");
        Files.writeString(web.resolve("two.txt"), "2");

        ServerConfig server = serverWithRoot(web);
        RouteConfig route = routeOf(server);
        route.directoryListing = true;

        HttpResponse response = StaticFileHandler.handle(
                get("/"), "/", "/", null, "", route, server);

        assertEquals("200 OK", response.status);
        String body = new String(response.body, StandardCharsets.UTF_8);
        assertTrue(body.contains("one.txt"));
        assertTrue(body.contains("two.txt"));
    }

    @Test
    void redirectsToTrailingSlashForDirectory() throws Exception {
        Path web = Files.createDirectories(tempDir.resolve("www"));
        Files.createDirectories(web.resolve("sub"));

        ServerConfig server = serverWithRoot(web);
        HttpResponse response = StaticFileHandler.handle(
                get("/sub"), "/sub", "/sub", null, "sub", routeOf(server), server);

        assertEquals("301 Moved Permanently", response.status);
        assertTrue(response.extraHeaders.contains("Location: /sub/"));
    }

    @Test
    void servesSingleFileRootOnlyForEmptyRelative() throws Exception {
        Path web = Files.createDirectories(tempDir.resolve("www"));
        Path single = Files.writeString(web.resolve("single.html"), "single file");

        ServerConfig server = new ServerConfig();
        server.baseDir = tempDir;
        RouteConfig route = new RouteConfig();
        route.path = "/";
        route.methods.add("GET");
        route.root = tempDir.relativize(single).toString();
        server.routes.add(route);

        HttpResponse ok = StaticFileHandler.handle(
                get("/"), "/", "/", null, "", route, server);
        assertEquals("200 OK", ok.status);
        assertEquals("single file", new String(ok.body, StandardCharsets.UTF_8));

        HttpResponse notFound = StaticFileHandler.handle(
                get("/other"), "/other", "/other", null, "other", route, server);
        assertEquals("404 Not Found", notFound.status);
    }

    @Test
    void returns403WhenIndexMissingAndListingDisabled() throws Exception {
        Path web = Files.createDirectories(tempDir.resolve("www"));
        Files.writeString(web.resolve("other.txt"), "x");

        ServerConfig server = serverWithRoot(web);
        HttpResponse response = StaticFileHandler.handle(
                get("/"), "/", "/", null, "", routeOf(server), server);

        assertEquals("403 Forbidden", response.status);
    }
}