package com.royalfare.security;

import org.springframework.http.HttpMethod;
import org.springframework.util.AntPathMatcher;

import java.util.List;

/** Access rules of /api/admin/** (port of routes/adminRoutes.js). */
public final class AdminRules {
    private AdminRules() {}

    public enum Kind { ANY_STAFF, PERMISSION, ROLE }

    public record Rule(HttpMethod method, String pattern, Kind kind, String value) {}

    private static final AntPathMatcher MATCHER = new AntPathMatcher();
    private static final String P = "/api/admin";

    private static Rule perm(HttpMethod m, String path, String perm) { return new Rule(m, P + path, Kind.PERMISSION, perm); }

    public static final List<Rule> RULES = List.of(
        new Rule(HttpMethod.GET, P + "/auth/me", Kind.ANY_STAFF, null),
        new Rule(HttpMethod.GET, P + "/overview", Kind.ANY_STAFF, null),
        new Rule(HttpMethod.GET, P + "/settings", Kind.ANY_STAFF, null),
        perm(HttpMethod.GET, "/reports/sales", Roles.VIEW_REPORTS),
        perm(HttpMethod.GET, "/orders", Roles.VIEW_ORDERS),
        perm(HttpMethod.GET, "/orders/*", Roles.VIEW_ORDERS),
        perm(HttpMethod.PUT, "/orders/*/status", Roles.UPDATE_ORDER_STATUS),
        perm(HttpMethod.POST, "/orders/*/assign-delivery", Roles.MANAGE_DELIVERIES),
        perm(HttpMethod.GET, "/deliveries", Roles.MANAGE_DELIVERIES),
        perm(HttpMethod.GET, "/deliveries/boys", Roles.MANAGE_DELIVERIES),
        perm(HttpMethod.POST, "/deliveries/boys", Roles.MANAGE_DELIVERIES),
        perm(HttpMethod.PUT, "/deliveries/boys/*/availability", Roles.MANAGE_DELIVERIES),
        new Rule(HttpMethod.GET, P + "/delivery/my-orders", Kind.ROLE, Roles.DELIVERY_BOY),
        new Rule(HttpMethod.PUT, P + "/delivery/orders/*/status", Kind.ROLE, Roles.DELIVERY_BOY),
        perm(HttpMethod.GET, "/staff", Roles.MANAGE_STAFF),
        perm(HttpMethod.GET, "/staff/requests", Roles.MANAGE_STAFF),
        perm(HttpMethod.POST, "/staff/requests/*/approve", Roles.MANAGE_STAFF),
        perm(HttpMethod.POST, "/staff/requests/*/reject", Roles.MANAGE_STAFF),
        perm(HttpMethod.POST, "/staff", Roles.MANAGE_STAFF),
        perm(HttpMethod.PUT, "/staff/*", Roles.MANAGE_STAFF),
        perm(HttpMethod.DELETE, "/staff/*", Roles.MANAGE_STAFF),
        perm(HttpMethod.POST, "/staff/*/reset-password", Roles.MANAGE_STAFF),
        perm(HttpMethod.GET, "/products", Roles.MANAGE_PRODUCTS),
        perm(HttpMethod.POST, "/products", Roles.MANAGE_PRODUCTS),
        perm(HttpMethod.PUT, "/products/*", Roles.MANAGE_PRODUCTS),
        perm(HttpMethod.DELETE, "/products/*", Roles.MANAGE_PRODUCTS),
        perm(HttpMethod.GET, "/categories", Roles.MANAGE_CATEGORIES),
        perm(HttpMethod.POST, "/categories", Roles.MANAGE_CATEGORIES),
        perm(HttpMethod.PUT, "/categories/*", Roles.MANAGE_CATEGORIES),
        perm(HttpMethod.DELETE, "/categories/*", Roles.MANAGE_CATEGORIES),
        perm(HttpMethod.GET, "/inventory", Roles.MANAGE_INVENTORY),
        perm(HttpMethod.POST, "/inventory", Roles.MANAGE_INVENTORY),
        perm(HttpMethod.POST, "/inventory/*/adjust", Roles.MANAGE_INVENTORY),
        perm(HttpMethod.DELETE, "/inventory/*", Roles.MANAGE_INVENTORY),
        perm(HttpMethod.GET, "/customers", Roles.MANAGE_CUSTOMERS),
        perm(HttpMethod.GET, "/customers/*", Roles.MANAGE_CUSTOMERS),
        perm(HttpMethod.PUT, "/customers/*/status", Roles.MANAGE_CUSTOMERS),
        perm(HttpMethod.GET, "/reservations", Roles.MANAGE_RESERVATIONS),
        perm(HttpMethod.PUT, "/reservations/*/status", Roles.MANAGE_RESERVATIONS),
        perm(HttpMethod.GET, "/payments", Roles.MANAGE_PAYMENTS),
        perm(HttpMethod.POST, "/payments/*/cash", Roles.MANAGE_PAYMENTS),
        perm(HttpMethod.GET, "/coupons", Roles.MANAGE_COUPONS),
        perm(HttpMethod.POST, "/coupons", Roles.MANAGE_COUPONS),
        perm(HttpMethod.PUT, "/coupons/*", Roles.MANAGE_COUPONS),
        perm(HttpMethod.DELETE, "/coupons/*", Roles.MANAGE_COUPONS),
        perm(HttpMethod.GET, "/reviews", Roles.MANAGE_REVIEWS),
        perm(HttpMethod.PUT, "/reviews/*/moderate", Roles.MANAGE_REVIEWS),
        perm(HttpMethod.DELETE, "/reviews/*", Roles.MANAGE_REVIEWS),
        new Rule(HttpMethod.GET, P + "/audit-logs", Kind.ROLE, Roles.SUPER_ADMIN),
        perm(HttpMethod.PUT, "/settings", Roles.MANAGE_SETTINGS));

    /** Rule for the request, or null when the route has no extra requirement. */
    public static Rule find(String method, String path) {
        for (Rule r : RULES) {
            if (r.method().name().equals(method) && MATCHER.match(r.pattern(), path)) return r;
        }
        return null;
    }
}
