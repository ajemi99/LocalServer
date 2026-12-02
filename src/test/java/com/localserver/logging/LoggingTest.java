package com.localserver.logging;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.junit.jupiter.api.Assertions.*;

class LoggingTest {

    private static final class CapturingHandler extends Handler {
        final List<String> messages = new ArrayList<>();

        @Override
        public void publish(LogRecord record) {
            messages.add(record.getMessage());
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    }

    private CapturingHandler attach() {
        CapturingHandler handler = new CapturingHandler();
        LoggingManger.logger().addHandler(handler);
        return handler;
    }

    // ---------- LogFileManager ----------

    @Test
    void logDirectoryIsAbsoluteAndNamedLogs() {
        Path dir = LogFileManager.logDirectory();
        assertTrue(dir.isAbsolute());
        assertEquals("logs", dir.getFileName().toString());
    }

    @Test
    void createRunLogFileCreatesDirectoryAndTimestampedName() throws IOException {
        Path file = LogFileManager.createRunLogFile();

        assertTrue(file.toFile().getParentFile().isDirectory());
        assertTrue(file.getFileName().toString().endsWith(".logs"));
    }

    // ---------- LoggingDebuger ----------

    @Test
    void printPrettyRendersScalar() {
        CapturingHandler handler = attach();
        try {
            LoggingDebuger.printPretty("hello");
            assertTrue(handler.messages.stream().anyMatch(m -> m.contains("hello")));
        } finally {
            LoggingManger.logger().removeHandler(handler);
        }
    }

    @Test
    void printPrettyRendersMapAndList() {
        CapturingHandler handler = attach();
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("name", "local");
            map.put("ports", List.of(8080L, 8081L));

            LoggingDebuger.printPretty(map);

            String joined = String.join("\n", handler.messages);
            assertTrue(joined.contains("name"));
            assertTrue(joined.contains("local"));
            assertTrue(joined.contains("8080"));
        } finally {
            LoggingManger.logger().removeHandler(handler);
        }
    }

    // ---------- LoggingManger ----------

    @Test
    void loggerIsAvailable() {
        assertNotNull(LoggingManger.logger());
        assertEquals("com.localserver", LoggingManger.logger().getName());
    }

    @Test
    void logMethodsDoNotThrow() {
        LoggingManger.log(Level.INFO, "info message");
        LoggingManger.log(Level.WARNING, "warn message", new RuntimeException("cause"));
        LoggingManger.info("info");
        LoggingManger.info("info with throwable", new RuntimeException("cause"));
        LoggingManger.warning("warning");
        LoggingManger.warning("warning with throwable", new RuntimeException("cause"));
        LoggingManger.severe("severe");
        LoggingManger.severe("severe with throwable", new RuntimeException("cause"));
        LoggingManger.config("config");
        LoggingManger.fine("fine");
        LoggingManger.finer("finer");
        LoggingManger.finest("finest");
    }

    @Test
    void shutdownClosesHandlers() {
        CapturingHandler handler = attach();
        LoggingManger.shutdown();
        assertFalse(LoggingManger.logger().getHandlers().length > 0
                && java.util.Arrays.asList(LoggingManger.logger().getHandlers()).contains(handler));
    }
}