package com.royalfare.security;

import com.royalfare.db.Db;
import com.royalfare.util.U;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Reads the Bearer token (if any), loads the account and exposes it as the authenticated principal.
 * Whether a route needs authentication is decided by the SecurityConfig rules; this filter never rejects requests.
 */
public class JwtAuthFilter extends OncePerRequestFilter {
    public static final String AUTH_ERROR = "authError";

    private final JwtService jwt;
    private final Db db;

    public JwtAuthFilter(JwtService jwt, Db db) {
        this.jwt = jwt;
        this.db = db;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
        throws ServletException, IOException {
        boolean admin = req.getRequestURI().startsWith("/api/admin");
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String userId = jwt.verify(header.substring(7), false);
            if (userId == null) {
                req.setAttribute(AUTH_ERROR, admin ? "Invalid or expired administrative token."
                    : "Invalid or expired authentication token.");
            } else {
                Map<String, Object> u = db.users.findById(userId);
                if (u == null) {
                    req.setAttribute(AUTH_ERROR, admin ? "Admin account not found." : "User account not found.");
                } else {
                    String role = U.strOr(u.get("role"), "customer");
                    List<String> perms = U.asList(u.get("permissions")).stream().map(String::valueOf).toList();
                    AuthUser principal = new AuthUser(String.valueOf(u.get("id")), (String) u.get("email"),
                        (String) u.get("firstName"), (String) u.get("lastName"), (String) u.get("phone"),
                        admin ? role.toUpperCase() : role, perms, U.strOr(u.get("status"), "active"),
                        (Boolean) u.get("isVerified"));
                    var auth = new UsernamePasswordAuthenticationToken(principal, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase())));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }
        chain.doFilter(req, res);
    }
}
