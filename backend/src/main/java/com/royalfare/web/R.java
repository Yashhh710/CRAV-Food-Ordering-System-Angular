package com.royalfare.web;

import com.royalfare.util.U;
import org.springframework.http.ResponseEntity;

import java.util.Map;

/** JSON response helpers: every API answers { success, message?, ... }. */
public final class R {
    private R() {}

    public static ResponseEntity<Map<String, Object>> ok(Object... kv) {
        Map<String, Object> m = U.map("success", true);
        m.putAll(U.map(kv));
        return ResponseEntity.ok(m);
    }

    public static ResponseEntity<Map<String, Object>> status(int status, Object... kv) {
        Map<String, Object> m = U.map("success", status < 400);
        m.putAll(U.map(kv));
        return ResponseEntity.status(status).body(m);
    }

    public static ResponseEntity<Map<String, Object>> fail(int status, String message, Object... extra) {
        Map<String, Object> m = U.map("success", false, "message", message);
        m.putAll(U.map(extra));
        return ResponseEntity.status(status).body(m);
    }
}
