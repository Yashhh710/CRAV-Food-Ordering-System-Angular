package com.royalfare.security;

import java.util.List;
import java.util.Map;

/** Staff roles and the permissions each one grants (port of config/roles.js). */
public final class Roles {
    private Roles() {}

    public static final String SUPER_ADMIN = "SUPER_ADMIN", ADMIN = "ADMIN", RESTAURANT_MANAGER = "RESTAURANT_MANAGER",
        ORDER_MANAGER = "ORDER_MANAGER", KITCHEN_STAFF = "KITCHEN_STAFF", DELIVERY_MANAGER = "DELIVERY_MANAGER",
        DELIVERY_BOY = "DELIVERY_BOY", CUSTOMER_SUPPORT = "CUSTOMER_SUPPORT", INVENTORY_MANAGER = "INVENTORY_MANAGER",
        CASHIER = "CASHIER", CUSTOMER = "CUSTOMER";

    public static final String MANAGE_ORDERS = "manage_orders", VIEW_ORDERS = "view_orders",
        UPDATE_ORDER_STATUS = "update_order_status", KITCHEN_VIEW = "kitchen_view", MANAGE_DELIVERIES = "manage_deliveries",
        DELIVERY_BOY_VIEW = "delivery_boy_view", MANAGE_STAFF = "manage_staff", MANAGE_PRODUCTS = "manage_products",
        MANAGE_CATEGORIES = "manage_categories", MANAGE_INVENTORY = "manage_inventory", MANAGE_CUSTOMERS = "manage_customers",
        MANAGE_RESERVATIONS = "manage_reservations", MANAGE_PAYMENTS = "manage_payments", VIEW_REPORTS = "view_reports",
        MANAGE_COUPONS = "manage_coupons", MANAGE_REVIEWS = "manage_reviews", VIEW_AUDIT_LOGS = "view_audit_logs",
        MANAGE_SETTINGS = "manage_settings";

    public static final Map<String, List<String>> ROLE_PERMISSIONS = Map.ofEntries(
        Map.entry(SUPER_ADMIN, List.of("*")),
        Map.entry(ADMIN, List.of(MANAGE_ORDERS, VIEW_ORDERS, UPDATE_ORDER_STATUS, KITCHEN_VIEW, MANAGE_DELIVERIES, MANAGE_PRODUCTS,
            MANAGE_CATEGORIES, MANAGE_INVENTORY, MANAGE_CUSTOMERS, MANAGE_RESERVATIONS, MANAGE_PAYMENTS, VIEW_REPORTS,
            MANAGE_COUPONS, MANAGE_REVIEWS, MANAGE_SETTINGS)),
        Map.entry(RESTAURANT_MANAGER, List.of(MANAGE_ORDERS, VIEW_ORDERS, UPDATE_ORDER_STATUS, KITCHEN_VIEW, MANAGE_DELIVERIES,
            MANAGE_PRODUCTS, MANAGE_CATEGORIES, MANAGE_INVENTORY, MANAGE_RESERVATIONS, VIEW_REPORTS, MANAGE_COUPONS, MANAGE_REVIEWS)),
        Map.entry(ORDER_MANAGER, List.of(VIEW_ORDERS, MANAGE_ORDERS, UPDATE_ORDER_STATUS, MANAGE_DELIVERIES)),
        Map.entry(KITCHEN_STAFF, List.of(VIEW_ORDERS, KITCHEN_VIEW, UPDATE_ORDER_STATUS)),
        Map.entry(DELIVERY_MANAGER, List.of(VIEW_ORDERS, MANAGE_DELIVERIES, UPDATE_ORDER_STATUS)),
        Map.entry(DELIVERY_BOY, List.of(DELIVERY_BOY_VIEW, UPDATE_ORDER_STATUS)),
        Map.entry(CUSTOMER_SUPPORT, List.of(VIEW_ORDERS, MANAGE_CUSTOMERS, MANAGE_REVIEWS, MANAGE_RESERVATIONS)),
        Map.entry(INVENTORY_MANAGER, List.of(MANAGE_INVENTORY, MANAGE_PRODUCTS, MANAGE_CATEGORIES)),
        Map.entry(CASHIER, List.of(VIEW_ORDERS, MANAGE_PAYMENTS)),
        Map.entry(CUSTOMER, List.<String>of()));

    public static boolean hasPermission(AuthUser user, String required) {
        if (user == null || user.role() == null || user.role().isEmpty()) return false;
        String role = user.role().toUpperCase();
        if (role.equals(SUPER_ADMIN)) return true;
        List<String> perms = ROLE_PERMISSIONS.getOrDefault(role, List.of());
        if (perms.contains("*") || perms.contains(required)) return true;
        List<String> own = user.permissions();
        return own != null && (own.contains("*") || own.contains(required));
    }
}
