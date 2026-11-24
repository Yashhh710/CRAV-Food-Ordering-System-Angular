package com.royalfare.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory per-IP limits on the authentication endpoints (port of middleware/rateLimiter.js). */
public class RateLimitFilter extends OncePerRequestFilter {
    private record Limit(String name, long windowMs, int max, String message) {}
    private static final class Entry { int count; long resetAt; }

    private static final Limit AUTH = new Limit("auth", 15 * 60 * 1000L, 50,
        "Too many authentication attempts. Please try again after 15 minutes.");
    private static final Limit OTP = new Limit("otp", 60 * 1000L, 5, "Too many OTP requests. Please wait a minute.");
    private static final Map<String, Limit> ROUTES = Map.of(
        "/api/auth/register", AUTH, "/api/auth/login", AUTH, "/api/auth/reset-password", AUTH,
        "/api/auth/verify-otp", OTP, "/api/auth/resend-otp", OTP, "/api/auth/forgot-password", OTP);

    private final Map<String, Entry> counters = new ConcurrentHashMap<>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !ROUTES.containsKey(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
        throws ServletException, IOException {
        Limit limit = ROUTES.get(req.getRequestURI());
        String key = limit.name() + "|" + req.getRemoteAddr();
        long now = System.currentTimeMillis();
        Entry e = counters.computeIfAbsent(key, k -> { Entry n = new Entry(); n.resetAt = now + limit.windowMs(); return n; });
        boolean blocked;
        synchronized (e) {
            if (now > e.resetAt) { e.count = 1; e.resetAt = now + limit.windowMs(); } else { e.count++; }
            blocked = e.count > limit.max();
        }
        if (blocked) {
            JsonErrors.write(res, 429, limit.message());
            return;
        }
        chain.doFilter(req, res);
    }
}
