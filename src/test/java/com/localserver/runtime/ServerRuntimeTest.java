package com.localserver.runtime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ServerRuntimeTest {

    @TempDir
    Path tempDir;

    private Path writeConfig(String body) throws IOException {
        Path file = tempDir.resolve("server.json");
        Files.writeString(file, body);
        return file;
    }

    @Test
    void exposesConfigPath() throws IOException {
        Path config = writeConfig("""
                {
                  "servers": [
                    {
                      "bindAddress": "127.0.0.1",
                      "ports": [8080],
                      "routes": [ { "path": "/", "root": "www" } ]
                    }
                  ]
                }
                """);

        ServerRuntime runtime = new ServerRuntime(config.toString());

        assertEquals(config.toString(), runtime.configPath());
    }

    @Test
    void throwsIOExceptionWhenConfigMissing() {
        Path missing = tempDir.resolve("does-not-exist.json");

        assertThrows(IOException.class, () -> new ServerRuntime(missing.toString()));
    }

    @Test
    void stopBeforeStartIsSafe() throws IOException {
        Path config = writeConfig("""
                { "servers": [ { "ports": [8080], "routes": [ { "path": "/", "root": "www" } ] } ] }
                """);

        ServerRuntime runtime = new ServerRuntime(config.toString());

        assertDoesNotThrow(runtime::stop);
    }

    @Test
    void rejectsInvalidConfiguration() throws IOException {
        Path config = writeConfig("{ \"servers\": [] }");

        assertThrows(IllegalArgumentException.class, () -> new ServerRuntime(config.toString()));
    }
}