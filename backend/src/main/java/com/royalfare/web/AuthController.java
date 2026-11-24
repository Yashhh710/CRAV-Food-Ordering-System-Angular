package com.royalfare.web;

import com.royalfare.db.Db;
import com.royalfare.security.JwtService;
import com.royalfare.service.EmailService;
import com.royalfare.util.U;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/** Customer registration, e-mail OTP verification, login, token refresh and password reset. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final Db db;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final EmailService email;

    public AuthController(Db db, PasswordEncoder encoder, JwtService jwt, EmailService email) {
        this.db = db; this.encoder = encoder; this.jwt = jwt; this.email = email;
    }

    private static String generateOtp() { return String.valueOf(U.randomInt(100000, 1000000)); }

    private String issueOtp(String cleanEmail) {
        String otp = generateOtp();
        db.otps.delete(U.map("email", cleanEmail));
        db.otps.insert(U.map("email", cleanEmail, "otp", otp,
            "expiresAt", Instant.now().plusSeconds(300).toString(), "createdAt", U.now()));
        return otp;
    }


    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody(required = false) Map<String, Object> b) {
        try {
            b = U.body(b);
            if (!U.has(b.get("firstName")) || !U.has(b.get("lastName")) || !U.has(b.get("email")) || !U.has(b.get("password"))) {
                return R.fail(400, "First name, last name, email, and password are required.");
            }
            String first = U.str(b.get("firstName")).trim(), last = U.str(b.get("lastName")).trim();
            String cleanEmail = U.str(b.get("email")).trim().toLowerCase();
            String cleanPhone = U.has(b.get("phone")) ? U.str(b.get("phone")).trim() : "";
            Map<String, Object> existing = db.users.findOne(U.map("email", cleanEmail));
            if (existing != null && Boolean.TRUE.equals(existing.get("isVerified"))) {
                return R.fail(400, "An account with this email already exists. Please log in.");
            }
            String hashed = encoder.encode(U.str(b.get("password")));
            String userId;
            if (existing != null) {
                userId = (String) existing.get("id");
                db.users.update(U.map("id", userId), U.map("firstName", first, "lastName", last, "phone", cleanPhone, "password", hashed));
            } else {
                Map<String, Object> u = db.users.insert(U.map("firstName", first, "lastName", last, "email", cleanEmail,
                    "phone", cleanPhone, "password", hashed, "role", "customer", "status", "active", "isVerified", false));
                userId = (String) u.get("id");
            }
            if (U.has(b.get("address")) && !U.str(b.get("address")).isBlank()) {
                db.addresses.insert(U.map("userId", userId, "firstName", first, "lastName", last, "email", cleanEmail,
                    "phone", cleanPhone, "address", U.str(b.get("address")).trim(), "address2", U.str(b.get("address2")).trim(),
                    "state", U.str(b.get("state")).trim(), "zipcode", U.str(b.get("zipcode")).trim(), "isDefault", true));
            }
            String otp = issueOtp(cleanEmail);
            email.sendOtpEmail(cleanEmail, otp, first);
            return R.status(201, "message", "Registration successful! A 6-digit OTP has been sent to your email.", "email", cleanEmail);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error during registration.");
        }
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<Map<String, Object>> verifyOtp(@RequestBody(required = false) Map<String, Object> b) {
        try {
            b = U.body(b);
            if (!U.has(b.get("email")) || !U.has(b.get("otp"))) return R.fail(400, "Email and OTP code are required.");
            String cleanEmail = U.str(b.get("email")).trim().toLowerCase(), cleanOtp = U.str(b.get("otp")).trim();
            Map<String, Object> record = db.otps.findOne(U.map("email", cleanEmail, "otp", cleanOtp));
            if (record == null) return R.fail(400, "Invalid OTP code. Please check and try again.");
            if (Instant.now().isAfter(Instant.parse((String) record.get("expiresAt")))) {
                return R.fail(400, "OTP has expired. Please request a new code.");
            }
            Map<String, Object> user = db.users.update(U.map("email", cleanEmail), U.map("isVerified", true));
            db.otps.delete(U.map("email", cleanEmail));
            if (user == null) return R.fail(404, "User not found.");
            String id = (String) user.get("id");
            return R.ok("message", "Email successfully verified! Welcome to CRAV.",
                "token", jwt.sign(id, (String) user.get("email"), false), "refreshToken", jwt.sign(id, (String) user.get("email"), true),
                "user", U.map("id", id, "firstName", user.get("firstName"), "lastName", user.get("lastName"),
                    "email", user.get("email"), "phone", user.get("phone"), "isVerified", true),
                "addresses", db.addresses.find(U.map("userId", id)));
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error during verification.");
        }
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<Map<String, Object>> resendOtp(@RequestBody(required = false) Map<String, Object> b) {
        try {
            b = U.body(b);
            if (!U.has(b.get("email"))) return R.fail(400, "Email is required.");
            String cleanEmail = U.str(b.get("email")).trim().toLowerCase();
            Map<String, Object> user = db.users.findOne(U.map("email", cleanEmail));
            if (user == null) return R.fail(404, "No account found with this email.");
            Map<String, Object> existing = db.otps.findOne(U.map("email", cleanEmail));
            if (existing != null) {
                long elapsed = System.currentTimeMillis() - Instant.parse((String) existing.get("createdAt")).toEpochMilli();
                if (elapsed < 60_000) {
                    long wait = (long) Math.ceil((60_000 - elapsed) / 1000.0);
                    return R.fail(429, "Please wait " + wait + " seconds before requesting a new OTP.");
                }
            }
            String otp = issueOtp(cleanEmail);
            email.sendOtpEmail(cleanEmail, otp, (String) user.get("firstName"));
            return R.ok("message", "A new 6-digit OTP code has been sent to your email.");
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error resending OTP.");
        }
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody(required = false) Map<String, Object> b) {
        try {
            b = U.body(b);
            if (!U.has(b.get("email")) || !U.has(b.get("password"))) return R.fail(400, "Email and password are required.");
            String cleanEmail = U.str(b.get("email")).trim().toLowerCase();
            Map<String, Object> user = db.users.findOne(U.map("email", cleanEmail));
            if (user == null) return R.fail(400, "Invalid email or password.");
            if (!matches(U.str(b.get("password")), (String) user.get("password"))) return R.fail(400, "Invalid email or password.");
            if (!Boolean.TRUE.equals(user.get("isVerified"))) {
                String otp = issueOtp(cleanEmail);
                email.sendOtpEmail(cleanEmail, otp, (String) user.get("firstName"));
                return R.fail(403, "Your email address is not verified yet. We have sent a verification code to your email.",
                    "unverified", true, "email", cleanEmail);
            }
            String id = (String) user.get("id");
            return R.ok("message", "Login successful! Welcome back.",
                "token", jwt.sign(id, (String) user.get("email"), false), "refreshToken", jwt.sign(id, (String) user.get("email"), true),
                "user", U.map("id", id, "firstName", user.get("firstName"), "lastName", user.get("lastName"), "email", user.get("email"),
                    "phone", user.get("phone"), "role", U.strOr(user.get("role"), "customer"), "isVerified", user.get("isVerified")),
                "addresses", db.addresses.find(U.map("userId", id)));
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error during login.");
        }
    }

    /** BCrypt hashes ($2a/$2b/$2y); falls back to plain comparison for legacy un-hashed values. */
    private boolean matches(String raw, String stored) {
        if (stored == null || stored.isEmpty()) return false;
        if (stored.startsWith("$2")) return encoder.matches(raw, stored);
        return raw.equals(stored);
    }

    @PostMapping("/refresh")
    public ResponseEntity<Map<String, Object>> refresh(@RequestBody(required = false) Map<String, Object> b) {
        b = U.body(b);
        if (!U.has(b.get("refreshToken"))) return R.fail(400, "Refresh token is required.");
        String userId = jwt.verify(U.str(b.get("refreshToken")), true);
        if (userId == null) return R.fail(401, "Invalid or expired refresh token.");
        Map<String, Object> user = db.users.findById(userId);
        if (user == null) return R.fail(401, "User not found.");
        return R.ok("token", jwt.sign((String) user.get("id"), (String) user.get("email"), false));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgot(@RequestBody(required = false) Map<String, Object> b) {
        try {
            b = U.body(b);
            if (!U.has(b.get("email"))) return R.fail(400, "Email is required.");
            String cleanEmail = U.str(b.get("email")).trim().toLowerCase();
            Map<String, Object> user = db.users.findOne(U.map("email", cleanEmail));
            if (user == null) return R.ok("message", "If this email exists in our system, an OTP code was sent.");
            String otp = issueOtp(cleanEmail);
            email.sendOtpEmail(cleanEmail, otp, (String) user.get("firstName"));
            return R.ok("message", "Password reset OTP has been sent to your email.");
        } catch (Exception e) {
            return R.fail(500, "Server error initiating password reset.");
        }
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> reset(@RequestBody(required = false) Map<String, Object> b) {
        try {
            b = U.body(b);
            if (!U.has(b.get("email")) || !U.has(b.get("otp")) || !U.has(b.get("newPassword"))) {
                return R.fail(400, "Email, OTP, and new password are required.");
            }
            String cleanEmail = U.str(b.get("email")).trim().toLowerCase(), cleanOtp = U.str(b.get("otp")).trim();
            Map<String, Object> record = db.otps.findOne(U.map("email", cleanEmail, "otp", cleanOtp));
            if (record == null || Instant.now().isAfter(Instant.parse((String) record.get("expiresAt")))) {
                return R.fail(400, "Invalid or expired OTP code.");
            }
            db.users.update(U.map("email", cleanEmail), U.map("password", encoder.encode(U.str(b.get("newPassword")))));
            db.otps.delete(U.map("email", cleanEmail));
            return R.ok("message", "Your password has been reset successfully. Please log in.");
        } catch (Exception e) {
            return R.fail(500, "Server error resetting password.");
        }
    }
}
