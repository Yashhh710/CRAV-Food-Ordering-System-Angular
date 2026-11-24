package com.royalfare.admin;

import com.royalfare.db.Db;
import com.royalfare.security.AuthUser;
import com.royalfare.service.AuditService;
import com.royalfare.util.U;
import com.royalfare.web.R;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Inventory, customers, table reservations and payments (staff side). */
@RestController
@RequestMapping("/api/admin")
public class AdminOpsController {
    private final Db db;
    private final AuditService audit;

    public AdminOpsController(Db db, AuditService audit) { this.db = db; this.audit = audit; }

    private static Instant ts(Object v) { try { return Instant.parse(U.str(v)); } catch (Exception e) { return Instant.EPOCH; } }
    private static int toInt(String s, int d) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return d; } }
    private static String lower(Object v) { return U.str(v).toLowerCase(); }
    private static String fullName(AuthUser me) { return U.str(me.firstName()) + " " + U.str(me.lastName()); }
    private static String n(Object v) { return String.valueOf(U.clean(U.num(v))); }

    private static Map<String, Object> page(List<Map<String, Object>> list, String page, String limit, int max, String key, Object... extra) {
        int total = list.size(), pageNum = Math.max(1, toInt(page, 1)), limitNum = Math.max(1, Math.min(max, toInt(limit, 20)));
        int start = Math.min((pageNum - 1) * limitNum, total);
        Map<String, Object> m = U.map("success", true);
        m.putAll(U.map(extra));
        m.put("total", total); m.put("page", pageNum); m.put("totalPages", Math.max(1, (int) Math.ceil(total / (double) limitNum)));
        m.put(key, new ArrayList<>(list.subList(start, Math.min(total, start + limitNum))));
        return m;
    }

    // ---------------- inventory ----------------
    @GetMapping("/inventory")
    public ResponseEntity<Map<String, Object>> inventory(@RequestParam(required = false) String category, @RequestParam(required = false) String search, @RequestParam(required = false) String lowStock) {
        List<Map<String, Object>> items = db.inventory.find();
        if (U.has(category) && !"all".equals(category)) items.removeIf(i -> !lower(i.get("category")).equals(category.toLowerCase()));
        if (U.has(search) && !search.isBlank()) {
            String q = search.trim().toLowerCase();
            items.removeIf(i -> !(lower(i.get("name")).contains(q) || lower(i.get("supplier")).contains(q)));
        }
        if ("true".equals(lowStock)) items.removeIf(i -> U.num(i.get("quantity")) > U.num(i.get("minThreshold")));
        long low = db.inventory.find().stream().filter(i -> U.num(i.get("quantity")) <= U.num(i.get("minThreshold"))).count();
        return R.ok("totalItems", items.size(), "lowStockCount", low, "inventory", items);
    }

    @PostMapping("/inventory")
    public ResponseEntity<Map<String, Object>> createItem(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (!U.has(b.get("name")) || !b.containsKey("quantity")) return R.fail(400, "Item name and quantity are required.");
            Object qty = U.clean(U.num(b.get("quantity")));
            double min = U.num(b.get("minThreshold"));
            Map<String, Object> item = db.inventory.insert(U.map("name", U.str(b.get("name")).trim(), "category", U.strOr(b.get("category"), "General"),
                "quantity", qty, "unit", U.strOr(b.get("unit"), "units"), "minThreshold", min != 0 ? U.clean(min) : 10,
                "supplier", U.strOr(b.get("supplier"), "Local Supplier").trim(),
                "history", List.of(U.map("type", "INITIAL_STOCK", "amount", qty, "resultingQuantity", qty, "reason", "Initial inventory intake", "actor", fullName(me), "timestamp", U.now()))));
            audit.log(me, "INVENTORY_ITEM_CREATED", (String) item.get("id"), "Added new inventory item: " + item.get("name") + " (" + n(item.get("quantity")) + " " + item.get("unit") + ")", req.getRemoteAddr());
            return R.status(201, "message", "Inventory item added successfully.", "item", item);
        } catch (Exception e) {
            return R.fail(500, "Server error adding inventory item.");
        }
    }

    @PostMapping("/inventory/{id}/adjust")
    public ResponseEntity<Map<String, Object>> adjust(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            Object adj = b.containsKey("adjustment") ? b.get("adjustment") : b.get("changeAmount");
            if (adj == null || !U.isNum(adj)) return R.fail(400, "Valid numerical adjustment amount is required.");
            Map<String, Object> item = db.inventory.findById(id);
            if (item == null) return R.fail(404, "Inventory item not found.");
            double change = U.num(adj), newQty = Math.max(0, U.num(item.get("quantity")) + change);
            List<Object> history = new ArrayList<>(U.asList(item.get("history")));
            history.add(U.map("type", U.has(b.get("type")) ? b.get("type") : (change >= 0 ? "STOCK_IN" : "STOCK_OUT"), "amount", U.clean(change),
                "resultingQuantity", U.clean(newQty), "reason", U.strOr(b.get("reason"), "Manual stock adjustment"), "actor", fullName(me), "timestamp", U.now()));
            Map<String, Object> updated = db.inventory.findByIdAndUpdate(id, U.map("quantity", U.clean(newQty), "history", history));
            audit.log(me, "STOCK_ADJUSTED", id, "Stock adjusted for " + item.get("name") + ": " + (change >= 0 ? "+" : "") + n(change) + " " + item.get("unit")
                + ". New balance: " + n(newQty) + ". Reason: " + U.strOr(b.get("reason"), "N/A"), req.getRemoteAddr());
            return R.ok("message", "Stock updated for " + item.get("name") + ". New quantity: " + n(newQty) + " " + item.get("unit") + ".", "item", updated, "inventory", updated);
        } catch (Exception e) {
            return R.fail(500, "Server error adjusting stock.");
        }
    }

    @DeleteMapping("/inventory/{id}")
    public ResponseEntity<Map<String, Object>> deleteItem(@AuthenticationPrincipal AuthUser me, @PathVariable String id, HttpServletRequest req) {
        Map<String, Object> item = db.inventory.findById(id);
        if (item == null) return R.fail(404, "Inventory item not found.");
        db.inventory.findByIdAndDelete(id);
        audit.log(me, "INVENTORY_ITEM_DELETED", id, "Removed inventory record: " + item.get("name"), req.getRemoteAddr());
        return R.ok("message", "Inventory item " + item.get("name") + " removed.");
    }

    // ---------------- customers ----------------
    private static boolean owns(Map<String, Object> o, Map<String, Object> user) {
        return U.same(o.get("userId"), user.get("id")) || (user.get("email") != null && user.get("email").equals(U.asMap(o.get("customer")).get("email")));
    }

    @GetMapping("/customers")
    public ResponseEntity<Map<String, Object>> customers(@RequestParam(required = false) String search, @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "1") String page, @RequestParam(defaultValue = "20") String limit) {
        List<Map<String, Object>> orders = db.orders.find();
        List<Map<String, Object>> list = db.users.find();
        list.removeIf(u -> U.has(u.get("role")) && !U.str(u.get("role")).equalsIgnoreCase("customer"));
        if (U.has(search) && !search.isBlank()) {
            String q = search.trim().toLowerCase();
            list.removeIf(c -> !((U.str(c.get("firstName")) + " " + U.str(c.get("lastName"))).toLowerCase().contains(q) || lower(c.get("email")).contains(q) || lower(c.get("phone")).contains(q)));
        }
        if (U.has(status) && !"all".equals(status)) list.removeIf(c -> !U.strOr(c.get("status"), "active").equalsIgnoreCase(status));
        list.sort(Comparator.comparing((Map<String, Object> c) -> ts(c.get("createdAt"))).reversed());
        int total = list.size(), pageNum = Math.max(1, toInt(page, 1)), limitNum = Math.max(1, Math.min(100, toInt(limit, 20)));
        int start = Math.min((pageNum - 1) * limitNum, total);
        List<Object> enriched = new ArrayList<>();
        for (Map<String, Object> c : list.subList(start, Math.min(total, start + limitNum))) {
            List<Map<String, Object>> mine = orders.stream().filter(o -> owns(o, c)).toList();
            double spent = mine.stream().mapToDouble(o -> U.num(o.get("total"))).sum();
            String name = (U.str(c.get("firstName")) + " " + U.str(c.get("lastName"))).trim();
            enriched.add(U.map("id", c.get("id"), "firstName", c.get("firstName"), "lastName", c.get("lastName"), "name", name.isEmpty() ? "Guest Customer" : name,
                "email", c.get("email"), "phone", U.strOr(c.get("phone"), "N/A"), "status", U.strOr(c.get("status"), "active"),
                "isVerified", U.has(c.get("isVerified")), "ordersCount", mine.size(), "totalSpent", Math.round(spent), "createdAt", c.get("createdAt"), "lastLogin", c.get("lastLogin")));
        }
        return R.ok("total", total, "page", pageNum, "totalPages", Math.max(1, (int) Math.ceil(total / (double) limitNum)), "customers", enriched);
    }

    @GetMapping("/customers/{id}")
    public ResponseEntity<Map<String, Object>> customer(@PathVariable String id) {
        Map<String, Object> u = db.users.findById(id);
        if (u == null) return R.fail(404, "Customer record not found.");
        List<Map<String, Object>> orders = db.orders.find();
        orders.removeIf(o -> !owns(o, u));
        List<Map<String, Object>> reservations = db.reservations.find();
        reservations.removeIf(r -> !(U.same(r.get("userId"), id) || (u.get("email") != null && u.get("email").equals(r.get("email")))));
        return R.ok("customer", U.map("id", u.get("id"), "firstName", u.get("firstName"), "lastName", u.get("lastName"), "email", u.get("email"),
            "phone", U.strOr(u.get("phone"), "N/A"), "status", U.strOr(u.get("status"), "active"), "isVerified", U.has(u.get("isVerified")),
            "createdAt", u.get("createdAt"), "orders", orders, "reservations", reservations));
    }

    @PutMapping("/customers/{id}/status")
    public ResponseEntity<Map<String, Object>> customerStatus(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        b = U.body(b);
        String status = U.str(b.get("status"));
        if (!List.of("active", "suspended").contains(status)) return R.fail(400, "Invalid status. Must be \"active\" or \"suspended\".");
        Map<String, Object> c = db.users.findById(id);
        if (c == null) return R.fail(404, "Customer record not found.");
        db.users.findByIdAndUpdate(id, U.map("status", status, "suspensionReason", status.equals("suspended") ? U.strOr(b.get("reason"), "Violation of terms") : null));
        audit.log(me, "CUSTOMER_STATUS_CHANGED", id, "Customer " + c.get("email") + " marked as " + status + ". Reason: " + U.strOr(b.get("reason"), "N/A"), req.getRemoteAddr());
        return R.ok("message", "Customer account marked as " + status + ".");
    }

    // ---------------- reservations ----------------
    @GetMapping("/reservations")
    public ResponseEntity<Map<String, Object>> reservations(@RequestParam(required = false) String status, @RequestParam(required = false) String date,
        @RequestParam(required = false) String search, @RequestParam(defaultValue = "1") String page, @RequestParam(defaultValue = "20") String limit) {
        List<Map<String, Object>> list = db.reservations.find();
        if (U.has(status) && !"all".equals(status)) { String s = status.trim().toLowerCase(); list.removeIf(r -> !U.strOr(r.get("status"), "pending").toLowerCase().equals(s)); }
        if (U.has(date)) list.removeIf(r -> !U.str(r.get("date")).startsWith(date));
        if (U.has(search) && !search.isBlank()) {
            String q = search.trim().toLowerCase();
            list.removeIf(r -> !(lower(U.has(r.get("id")) ? r.get("id") : r.get("bookingId")).contains(q)
                || lower(U.has(r.get("guestName")) ? r.get("guestName") : r.get("name")).contains(q) || lower(r.get("email")).contains(q) || lower(r.get("phone")).contains(q)));
        }
        list.sort(Comparator.comparing((Map<String, Object> r) -> ts(U.has(r.get("createdAt")) ? r.get("createdAt") : r.get("date"))).reversed());
        return ResponseEntity.ok(page(list, page, limit, 100, "reservations"));
    }

    @PutMapping("/reservations/{id}/status")
    public ResponseEntity<Map<String, Object>> reservationStatus(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            List<String> valid = List.of("confirmed", "rejected", "cancelled", "completed", "pending");
            String status = U.str(b.get("status"));
            if (!U.has(status) || !valid.contains(status.toLowerCase())) return R.fail(400, "Invalid status. Valid values: " + String.join(", ", valid));
            Map<String, Object> r = db.reservations.findById(id);
            if (r == null) r = db.reservations.findOne(U.map("bookingId", id));
            if (r == null) return R.fail(404, "Reservation record not found.");
            Object reason = b.get("reason"), notes = b.get("notes");
            if (status.equals("rejected") && !U.has(reason) && !U.has(notes)) return R.fail(400, "Rejection reason is required.");
            String note = U.has(notes) ? U.str(notes) : U.has(reason) ? U.str(reason) : "Status changed to " + status;
            Map<String, Object> updated = db.reservations.findByIdAndUpdate((String) r.get("id"),
                U.map("status", status.toLowerCase(), "adminNotes", note, "updatedBy", fullName(me), "updatedAt", U.now()));
            audit.log(me, "RESERVATION_STATUS_CHANGED", (String) r.get("id"), "Reservation #" + U.strOr(r.get("bookingId"), U.str(r.get("id"))) + " status changed to " + status
                + ". Reason/Notes: " + (U.has(notes) ? U.str(notes) : U.has(reason) ? U.str(reason) : "N/A"), req.getRemoteAddr());
            return R.ok("message", "Reservation marked as " + status + ".", "reservation", updated);
        } catch (Exception e) {
            return R.fail(500, "Server error updating reservation.");
        }
    }

    // ---------------- payments ----------------
    @GetMapping("/payments")
    public ResponseEntity<Map<String, Object>> payments(@RequestParam(required = false) String status, @RequestParam(required = false) String method,
        @RequestParam(defaultValue = "1") String page, @RequestParam(defaultValue = "20") String limit) {
        List<Map<String, Object>> orders = db.orders.find();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> o : orders) {
            Map<String, Object> p = U.asMap(o.get("payment")), c = U.asMap(o.get("customer"));
            String fallbackName = (U.str(c.get("firstName")) + " " + U.str(c.get("lastName"))).trim();
            String digits = U.str(o.get("id")).replaceAll("[^0-9]", "");
            Object paidAt = U.has(p.get("paidAt")) ? p.get("paidAt") : ("Paid".equals(p.get("status")) ? o.get("updatedAt") : null);
            list.add(U.map("orderId", o.get("id"), "customerName", U.has(c.get("name")) ? c.get("name") : (fallbackName.isEmpty() ? "Customer" : fallbackName),
                "customerEmail", U.strOr(c.get("email"), "N/A"), "total", U.clean(U.num(o.get("total"))), "subtotal", U.clean(U.num(o.get("subtotal"))),
                "discount", U.clean(U.num(o.get("discount"))), "delivery", U.clean(U.num(o.get("delivery"))),
                "method", U.strOr(p.get("method"), "CRAV Demo QR Payment"), "status", U.strOr(p.get("status"), "Pending"),
                "isDemo", p.containsKey("isDemo") ? U.has(p.get("isDemo")) : true,
                "transactionId", U.has(p.get("transactionId")) ? p.get("transactionId") : "SIM-" + digits.substring(0, Math.min(8, digits.length())),
                "paidAt", paidAt, "createdAt", o.get("createdAt")));
        }
        if (U.has(status) && !"all".equals(status)) list.removeIf(p -> !lower(p.get("status")).equals(status.toLowerCase()));
        if (U.has(method) && !"all".equals(method)) list.removeIf(p -> !lower(p.get("method")).contains(method.toLowerCase()));
        list.sort(Comparator.comparing((Map<String, Object> p) -> ts(p.get("createdAt"))).reversed());
        double allValue = orders.stream().mapToDouble(o -> U.num(o.get("total"))).sum();
        List<Map<String, Object>> paid = list.stream().filter(p -> lower(p.get("status")).equals("paid")).toList();
        double collected = paid.stream().mapToDouble(p -> U.num(p.get("total"))).sum();
        double demo = paid.stream().filter(p -> Boolean.TRUE.equals(p.get("isDemo"))).mapToDouble(p -> U.num(p.get("total"))).sum();
        Map<String, Object> body = page(list, page, limit, 100, "payments");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("metrics", U.map("totalOrdersValue", Math.round(allValue), "totalCollected", Math.round(collected),
            "demoSimulatedTotal", Math.round(demo), "pendingTotal", Math.round(allValue - collected)));
        out.put("total", body.get("total")); out.put("page", body.get("page")); out.put("totalPages", body.get("totalPages")); out.put("payments", body.get("payments"));
        return ResponseEntity.ok(out);
    }

    @PostMapping("/payments/{orderId}/cash")
    public ResponseEntity<Map<String, Object>> cash(@AuthenticationPrincipal AuthUser me, @PathVariable String orderId, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            Map<String, Object> order = db.orders.findById(orderId);
            if (order == null) order = db.orders.findOne(U.map("id", orderId));
            if (order == null) return R.fail(404, "Order record not found.");
            Map<String, Object> pay = new LinkedHashMap<>(U.asMap(order.get("payment")));
            double received = U.num(b.get("amountReceived")) != 0 ? U.num(b.get("amountReceived")) : U.num(order.get("total"));
            pay.put("method", "Cash Received (Counter / Delivery)"); pay.put("status", "Paid"); pay.put("isDemo", false);
            pay.put("amountReceived", U.clean(received)); pay.put("receivedBy", fullName(me)); pay.put("paidAt", U.now());
            pay.put("notes", U.strOr(b.get("notes"), "Cash payment verified at checkout counter"));
            Map<String, Object> updated = db.orders.findByIdAndUpdate((String) order.get("id"), U.map("payment", pay));
            audit.log(me, "CASH_PAYMENT_RECORDED", (String) order.get("id"), "Cashier recorded physical cash payment of \u20B9" + n(received) + " for Order " + order.get("id"), req.getRemoteAddr());
            return R.ok("message", "Cash payment recorded successfully for order " + order.get("id") + ".", "order", updated, "payment", pay);
        } catch (Exception e) {
            return R.fail(500, "Server error recording cash payment.");
        }
    }
}
