package com.appsbj.sigan.controller;

import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.ServerSocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DevConsoleRedirectControllerTest {

    @Test
    void mapsConsolePathsOntoDevServer() {
        String base = DevConsoleRedirectController.normalizeBase("http://localhost:5173/console/");
        assertEquals("http://localhost:5173/console", base);
        assertEquals("http://localhost:5173/console/",
                DevConsoleRedirectController.targetUrl(base, "/console", null));
        assertEquals("http://localhost:5173/console/",
                DevConsoleRedirectController.targetUrl(base, "/console/", null));
        assertEquals("http://localhost:5173/console/login?kicked=1",
                DevConsoleRedirectController.targetUrl(base, "/console/login", "kicked=1"));
    }

    @Test
    void detectsWhetherDevPortIsListening() throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            int port = server.getLocalPort();
            assertTrue(DevConsoleRedirectController.portOpen("http://127.0.0.1:" + port + "/console"));
        }
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("::1"))) {
            int port = server.getLocalPort();
            assertTrue(DevConsoleRedirectController.portOpen("http://localhost:" + port + "/console"));
        }
        assertFalse(DevConsoleRedirectController.portOpen("http://127.0.0.1:1/console"));
    }
}
