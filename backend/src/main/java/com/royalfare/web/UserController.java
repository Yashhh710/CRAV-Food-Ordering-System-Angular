package com.royalfare.web;

import com.royalfare.db.Db;
import com.royalfare.security.AuthUser;
import com.royalfare.util.U;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Signed-in customer: profile, password and saved delivery addresses. */
@RestController
@RequestMapping("/api/user")
public class UserController {
    private final Db db;
    private final PasswordEncoder encoder;

    public UserController(Db db, PasswordEncoder encoder) { this.db = db; this.encoder = encoder; }

    private static String or(Object v, String fallback) { return U.has(v) ? U.str(v).trim() : U.str(fallback).trim(); }

    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> profile(@AuthenticationPrincipal AuthUser me) {
        Map<String, Object> user = db.users.findById(me.id());
        if (user == null) return R.fail(404, "User not found.");
        return R.ok("user", U.map("id", user.get("id"), "firstName", user.get("firstName"), "lastName", user.get("lastName"),
                "email", user.get("email"), "phone", user.get("phone"), "isVerified", user.get("isVerified"), "createdAt", user.get("createdAt")),
            "addresses", db.addresses.find(U.map("userId", me.id())),
            "orderCount", db.orders.find(U.map("userId", me.id())).size(),
            "reservationCount", db.reservations.find(U.map("userId", me.id())).size());
    }

    @PutMapping("/profile")
    public ResponseEntity<Map<String, Object>> updateProfile(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b) {
        b = U.body(b);
        Map<String, Object> u = db.users.update(U.map("id", me.id()), U.map("firstName", or(b.get("firstName"), me.firstName()),
            "lastName", or(b.get("lastName"), me.lastName()), "phone", or(b.get("phone"), me.phone())));
        if (u == null) return R.fail(500, "Server error updating profile.");
        return R.ok("message", "Profile updated successfully.", "user", U.map("id", u.get("id"), "firstName", u.get("firstName"),
            "lastName", u.get("lastName"), "email", u.get("email"), "phone", u.get("phone")));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, Object>> changePassword(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b) {
        b = U.body(b);
        if (!U.has(b.get("currentPassword")) || !U.has(b.get("newPassword"))) return R.fail(400, "Current and new password are required.");
        Map<String, Object> user = db.users.findById(me.id());
        String stored = user == null ? null : (String) user.get("password");
        boolean ok = stored != null && (stored.startsWith("$2") ? encoder.matches(U.str(b.get("currentPassword")), stored) : stored.equals(U.str(b.get("currentPassword"))));
        if (!ok) return R.fail(400, "Incorrect current password.");
        db.users.update(U.map("id", me.id()), U.map("password", encoder.encode(U.str(b.get("newPassword")))));
        return R.ok("message", "Password changed successfully.");
    }

    @GetMapping("/addresses")
    public ResponseEntity<Map<String, Object>> addresses(@AuthenticationPrincipal AuthUser me) {
        return R.ok("addresses", db.addresses.find(U.map("userId", me.id())));
    }

    private void clearDefaults(String userId) {
        for (Map<String, Object> a : db.addresses.find(U.map("userId", userId))) db.addresses.update(U.map("id", a.get("id")), U.map("isDefault", false));
    }

    @PostMapping("/addresses")
    public ResponseEntity<Map<String, Object>> addAddress(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b) {
        b = U.body(b);
        if (!U.has(b.get("address")) || !U.has(b.get("state")) || !U.has(b.get("zipcode"))) return R.fail(400, "Address, state, and zipcode are required.");
        boolean isDefault = U.has(b.get("isDefault"));
        if (isDefault) clearDefaults(me.id());
        Map<String, Object> addr = db.addresses.insert(U.map("userId", me.id(), "firstName", or(b.get("firstName"), me.firstName()),
            "lastName", or(b.get("lastName"), me.lastName()), "email", or(b.get("email"), me.email()), "phone", or(b.get("phone"), me.phone()),
            "address", U.str(b.get("address")).trim(), "address2", U.str(b.get("address2")).trim(), "state", U.str(b.get("state")).trim(),
            "zipcode", U.str(b.get("zipcode")).trim(), "isDefault", isDefault));
        return R.status(201, "message", "Address saved successfully.", "address", addr);
    }

    private Map<String, Object> owned(String id, AuthUser me) {
        Map<String, Object> a = db.addresses.findById(id);
        return a == null || !me.id().equals(a.get("userId")) ? null : a;
    }

    private static String pick(Map<String, Object> b, String key, Map<String, Object> cur) {
        return (b.containsKey(key) ? U.str(b.get(key)) : U.str(cur.get(key))).trim();
    }

    @PutMapping("/addresses/{id}")
    public ResponseEntity<Map<String, Object>> updateAddress(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b) {
        Map<String, Object> addr = owned(id, me);
        if (addr == null) return R.fail(404, "Address not found or unauthorized.");
        b = U.body(b);
        if (U.has(b.get("isDefault"))) clearDefaults(me.id());
        Map<String, Object> updated = db.addresses.update(U.map("id", id), U.map("firstName", pick(b, "firstName", addr),
            "lastName", pick(b, "lastName", addr), "email", pick(b, "email", addr), "phone", pick(b, "phone", addr),
            "address", pick(b, "address", addr), "address2", pick(b, "address2", addr), "state", pick(b, "state", addr),
            "zipcode", pick(b, "zipcode", addr), "isDefault", b.containsKey("isDefault") ? U.has(b.get("isDefault")) : addr.get("isDefault")));
        return R.ok("message", "Address updated successfully.", "address", updated);
    }

    @DeleteMapping("/addresses/{id}")
    public ResponseEntity<Map<String, Object>> deleteAddress(@AuthenticationPrincipal AuthUser me, @PathVariable String id) {
        if (owned(id, me) == null) return R.fail(404, "Address not found.");
        db.addresses.delete(U.map("id", id));
        return R.ok("message", "Address removed successfully.");
    }

    @PutMapping("/addresses/{id}/default")
    public ResponseEntity<Map<String, Object>> setDefault(@AuthenticationPrincipal AuthUser me, @PathVariable String id) {
        if (owned(id, me) == null) return R.fail(404, "Address not found.");
        for (Map<String, Object> a : db.addresses.find(U.map("userId", me.id()))) {
            db.addresses.update(U.map("id", a.get("id")), U.map("isDefault", a.get("id").equals(id)));
        }
        return R.ok("message", "Default address updated.");
    }
}
