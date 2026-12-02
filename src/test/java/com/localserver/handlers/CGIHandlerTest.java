package com.localserver.handlers;

import com.localserver.config.ServerConfig;
import com.localserver.http.HttpRequest;
import com.localserver.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class CGIHandlerTest {

    @TempDir
    Path tempDir;

    // ---------- computePathInfo (pure) ----------

    @Test
    void computePathInfoReturnsExtraPathBelowScript() {
        assertEquals("/extra", CGIHandler.computePathInfo("/cgi/test.py/extra", "/cgi/test.py"));
        assertEquals("/a/b", CGIHandler.computePathInfo("/cgi/test.py/a/b", "/cgi/test.py"));
    }

    @Test
    void computePathInfoStripsQueryString() {
        assertEquals("/extra", CGIHandler.computePathInfo("/cgi/test.py/extra?x=1", "/cgi/test.py"));
    }

    @Test
    void computePathInfoReturnsEmptyForExactMatch() {
        assertEquals("", CGIHandler.computePathInfo("/cgi/test.py", "/cgi/test.py"));
    }

    @Test
    void computePathInfoReturnsEmptyWhenNoMatch() {
        assertEquals("", CGIHandler.computePathInfo("/other/place", "/cgi/test.py"));
    }

    @Test
    void computePathInfoHandlesNulls() {
        assertEquals("", CGIHandler.computePathInfo(null, "/cgi/test.py"));
        assertEquals("", CGIHandler.computePathInfo("/cgi/test.py", null));
        assertEquals("", CGIHandler.computePathInfo(null, null));
    }

    // ---------- execute (integration with a real process) ----------

    private HttpRequest request(String method, String path, String host) {
        HttpRequest request = new HttpRequest();
        request.method = method;
        request.path = path;
        request.version = "HTTP/1.1";
        request.headers = new HashMap<>();
        if (host != null) {
            request.headers.put("Host", host);
        }
        request.body = new byte[0];
        return request;
    }

    private ServerConfig server() {
        ServerConfig server = new ServerConfig();
        server.baseDir = tempDir;
        server.ports.add(8080);
        return server;
    }

    @Test
    void executesScriptAndParsesHeaders() throws Exception {
        assumeTrue(isUnix(), "requires a POSIX shell");

        Path script = Files.writeString(tempDir.resolve("script.sh"),
                "#!/bin/sh\nprintf 'Content-Type: text/plain\\r\\n\\r\\nhello cgi'\n");

        HttpResponse response = CGIHandler.execute(
                request("GET", "/cgi/script.sh", "localhost:8080"),
                script, "sh", server(), "/cgi/script.sh", "/cgi/", null);

        assertEquals("200 OK", response.status);
        assertEquals("text/plain", response.contentType);
        assertEquals("hello cgi", new String(response.body, StandardCharsets.UTF_8));
    }

    @Test
    void returns500WhenScriptExitsNonZero() throws Exception {
        assumeTrue(isUnix(), "requires a POSIX shell");

        Path script = Files.writeString(tempDir.resolve("fail.sh"),
                "#!/bin/sh\nexit 3\n");

        HttpResponse response = CGIHandler.execute(
                request("GET", "/cgi/fail.sh", "localhost"),
                script, "sh", server(), "/cgi/fail.sh", "/cgi/", null);

        assertEquals("500 Internal Server Error", response.status);
    }

    @Test
    void returns500WhenInterpreterMissing() {
        Path script = tempDir.resolve("script.sh");
        HttpResponse response = CGIHandler.execute(
                request("GET", "/cgi/script.sh", "localhost"),
                script, "definitely-not-a-real-interpreter-xyz", server(),
                "/cgi/script.sh", "/cgi/", null);

        assertEquals("500 Internal Server Error", response.status);
    }

    private static boolean isUnix() {
        String os = System.getProperty("os.name", "").toLowerCase();
        return os.contains("nix") || os.contains("nux") || os.contains("mac");
    }
}