package com.royalfare.security;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

final class JsonErrors {
    private JsonErrors() {}

    static void write(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        String safe = message.replace("\\", "\\\\").replace("\"", "\\\"");
        res.getOutputStream().write(("{\"success\":false,\"message\":\"" + safe + "\"}").getBytes(StandardCharsets.UTF_8));
    }
}
