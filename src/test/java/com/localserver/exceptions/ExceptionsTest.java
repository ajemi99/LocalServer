package com.localserver.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionsTest {

    @Test
    void configurationExceptionCarriesMessage() {
        ConfigurationException e = new ConfigurationException("bad config");
        assertEquals("bad config", e.getMessage());
        assertNull(e.getCause());
        assertTrue(e instanceof Exception);
    }

    @Test
    void configurationExceptionCarriesCause() {
        Throwable cause = new RuntimeException("root");
        ConfigurationException e = new ConfigurationException(cause);
        assertSame(cause, e.getCause());

        ConfigurationException withMsg = new ConfigurationException("wrapped", cause);
        assertEquals("wrapped", withMsg.getMessage());
        assertSame(cause, withMsg.getCause());
    }

    @Test
    void httpExceptionIsUnchecked() {
        HttpException e = new HttpException("boom");
        assertEquals("boom", e.getMessage());
        assertTrue(e instanceof RuntimeException);

        Throwable cause = new IllegalStateException("cause");
        HttpException withCause = new HttpException("wrapped", cause);
        assertSame(cause, withCause.getCause());

        HttpException onlyCause = new HttpException(cause);
        assertSame(cause, onlyCause.getCause());
    }

    @Test
    void serverStartupExceptionCarriesMessageAndCause() {
        ServerStartupException e = new ServerStartupException("cannot start");
        assertEquals("cannot start", e.getMessage());
        assertTrue(e instanceof Exception);

        Throwable cause = new java.io.IOException("port in use");
        ServerStartupException withCause = new ServerStartupException("wrapped", cause);
        assertSame(cause, withCause.getCause());

        ServerStartupException onlyCause = new ServerStartupException(cause);
        assertSame(cause, onlyCause.getCause());
    }

    @Test
    void exceptionsAreSerializable() {
        ConfigurationException e = new ConfigurationException("serializable");
        assertTrue(java.io.Serializable.class.isAssignableFrom(e.getClass()));
    }
}