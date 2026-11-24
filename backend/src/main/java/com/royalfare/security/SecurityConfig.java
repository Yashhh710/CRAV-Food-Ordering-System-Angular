package com.royalfare.security;

import com.royalfare.db.Db;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Stateless JWT security. Public: storefront, public API, customer auth endpoints.
 * Customer-only: /api/user/**, my-orders, my-reservations. Staff: /api/admin/** with the permission table in AdminRules.
 */
@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(10); }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOriginPatterns(List.of("*"));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS", "HEAD"));
        c.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource s = new UrlBasedCorsConfigurationSource();
        s.registerCorsConfiguration("/**", c);
        return s;
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtService jwt, Db db) throws Exception {
        AuthorizationManager<RequestAuthorizationContext> staff = (authSupplier, ctx) -> {
            var auth = authSupplier.get();
            HttpServletRequest req = ctx.getRequest();
            if (auth == null || !(auth.getPrincipal() instanceof AuthUser user)) return new AuthorizationDecision(false);
            String role = user.role() == null ? "" : user.role().toUpperCase();
            if (role.isEmpty() || role.equals(Roles.CUSTOMER)) {
                req.setAttribute("deniedMessage", "Access denied. Privileged staff account required.");
                return new AuthorizationDecision(false);
            }
            if ("inactive".equals(user.status()) || "suspended".equals(user.status())) {
                req.setAttribute("deniedMessage", "Account is deactivated. Contact the Super Admin.");
                return new AuthorizationDecision(false);
            }
            AdminRules.Rule rule = AdminRules.find(req.getMethod(), req.getRequestURI());
            if (rule == null || rule.kind() == AdminRules.Kind.ANY_STAFF) return new AuthorizationDecision(true);
            if (rule.kind() == AdminRules.Kind.ROLE) {
                if (role.equals(Roles.SUPER_ADMIN) || role.equals(rule.value())) return new AuthorizationDecision(true);
                req.setAttribute("deniedMessage", "Access forbidden for role: " + role + ".");
                return new AuthorizationDecision(false);
            }
            if (Roles.hasPermission(user, rule.value())) return new AuthorizationDecision(true);
            req.setAttribute("deniedMessage", "Permission denied: " + rule.value() + ".");
            return new AuthorizationDecision(false);
        };

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(h -> h.cacheControl(c -> c.disable()))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/admin/auth/login", "/api/admin/auth/request-access").permitAll()
                .requestMatchers("/api/admin/**").access(staff)
                .requestMatchers("/api/user/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/orders/my-orders", "/api/reservations/my-reservations").authenticated()
                .anyRequest().permitAll())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) -> {
                    Object msg = req.getAttribute(JwtAuthFilter.AUTH_ERROR);
                    JsonErrors.write(res, 401, msg != null ? String.valueOf(msg) : "Authentication required. No token provided.");
                })
                .accessDeniedHandler((req, res, ex) -> {
                    Object msg = req.getAttribute("deniedMessage");
                    JsonErrors.write(res, 403, msg != null ? String.valueOf(msg) : "Access denied.");
                }))
            .addFilterBefore(new RateLimitFilter(), UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(new JwtAuthFilter(jwt, db), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
