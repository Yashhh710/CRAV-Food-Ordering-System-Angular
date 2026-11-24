package com.royalfare.admin;

import com.royalfare.db.Db;
import com.royalfare.security.AuthUser;
import com.royalfare.security.Roles;
import com.royalfare.service.AuditService;
import com.royalfare.util.U;
import com.royalfare.web.R;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Staff view of orders, status transitions, delivery assignment and the delivery-partner fleet / portal. */
@RestController
@RequestMapping("/api/admin")
public class AdminOrdersController {
    private static final List<String> VALID_STAGES = List.of("ORDER PLACED", "ORDER CONFIRMED", "PREPARING", "READY FOR PICKUP",
        "ASSIGNED TO DELIVERY BOY", "PICKED UP", "OUT FOR DELIVERY", "DELIVERED", "CANCELLED", "REJECTED");
    private static final List<String> ACTIVE = List.of("ASSIGNED TO DELIVERY BOY", "PICKED UP", "OUT FOR DELIVERY");
    private static final List<String> FAILED = List.of("FAILED", "DELIVERY FAILED");

    private final Db db;
    private final AuditService audit;
    private final PasswordEncoder encoder;

    public AdminOrdersController(Db db, AuditService audit, PasswordEncoder encoder) { this.db = db; this.audit = audit; this.encoder = encoder; }

    private static Instant ts(Object v) { try { return Instant.parse(U.str(v)); } catch (Exception e) { return Instant.EPOCH; } }
    private static int toInt(String s, int d) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return d; } }
    private static void newestFirst(List<Map<String, Object>> l) { l.sort(Comparator.comparing((Map<String, Object> o) -> ts(o.get("createdAt"))).reversed()); }
    private static String lower(Object v) { return U.str(v).toLowerCase(); }

    private Map<String, Object> findOrder(String id) {
        Map<String, Object> o = db.orders.findById(id);
        return o != null ? o : db.orders.findOne(U.map("id", id));
    }

    private static Map<String, Object> by(AuthUser me, String roleOverride) {
        return U.map("id", me.id(), "name", (U.str(me.firstName()) + " " + U.str(me.lastName())).trim(), "role", roleOverride != null ? roleOverride : me.role());
    }

    private static List<Object> timelineOf(Map<String, Object> order) { return new ArrayList<>(U.asList(order.get("timeline"))); }

    // ---------------- orders ----------------
    @GetMapping("/orders")
    public ResponseEntity<Map<String, Object>> orders(@RequestParam(required = false) String search, @RequestParam(required = false) String status,
        @RequestParam(required = false) String paymentStatus, @RequestParam(required = false) String date,
        @RequestParam(defaultValue = "1") String page, @RequestParam(defaultValue = "20") String limit) {
        List<Map<String, Object>> list = db.orders.find();
        if (U.has(search) && !search.isBlank()) {
            String q = search.trim().toLowerCase();
            list.removeIf(o -> {
                Map<String, Object> c = U.asMap(o.get("customer"));
                String name = (U.str(c.get("name")) + " " + U.str(c.get("firstName")) + " " + U.str(c.get("lastName"))).toLowerCase();
                return !(lower(o.get("id")).contains(q) || name.contains(q) || lower(c.get("email")).contains(q) || lower(c.get("phone")).contains(q));
            });
        }
        if (U.has(status) && !"all".equals(status)) { String s = status.trim().toUpperCase(); list.removeIf(o -> !U.str(o.get("stage")).toUpperCase().equals(s)); }
        if (U.has(paymentStatus) && !"all".equals(paymentStatus)) {
            String ps = paymentStatus.trim().toLowerCase();
            list.removeIf(o -> !lower(U.asMap(o.get("payment")).get("status")).equals(ps));
        }
        if (U.has(date)) list.removeIf(o -> !U.str(o.get("createdAt")).startsWith(date));
        newestFirst(list);
        int total = list.size(), pageNum = Math.max(1, toInt(page, 1)), limitNum = Math.max(1, Math.min(100, toInt(limit, 20)));
        int start = Math.min((pageNum - 1) * limitNum, total);
        return R.ok("total", total, "page", pageNum, "totalPages", Math.max(1, (int) Math.ceil(total / (double) limitNum)),
            "orders", new ArrayList<>(list.subList(start, Math.min(total, start + limitNum))));
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<Map<String, Object>> order(@PathVariable String id) {
        Map<String, Object> o = findOrder(id);
        return o == null ? R.fail(404, "Order not found.") : R.ok("order", o);
    }

    @PutMapping("/orders/{id}/status")
    public ResponseEntity<Map<String, Object>> updateStatus(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            Object stage = U.has(b.get("stage")) ? b.get("stage") : b.get("status");
            if (!U.has(stage)) return R.fail(400, "New order status is required.");
            String target = U.str(stage).trim().toUpperCase();
            if (!VALID_STAGES.contains(target)) return R.fail(400, "Invalid stage: " + stage + ". Valid stages are: " + String.join(", ", VALID_STAGES));
            Map<String, Object> order = findOrder(id);
            if (order == null) return R.fail(404, "Order not found.");
            if (Roles.KITCHEN_STAFF.equals(me.role()) && !List.of("PREPARING", "READY FOR PICKUP").contains(target)) {
                return R.fail(403, "Kitchen staff can only update cooking and ready status.");
            }
            Object note = b.get("note"), reason = b.get("reason");
            if (List.of("CANCELLED", "REJECTED").contains(target) && !U.has(reason) && !U.has(note)) {
                return R.fail(400, "A reason is required when rejecting or cancelling an order.");
            }
            List<Object> timeline = timelineOf(order);
            timeline.add(U.map("stage", target, "note", U.has(note) ? note : U.has(reason) ? reason : "Status updated to " + target, "updatedBy", by(me, null), "timestamp", U.now()));
            Map<String, Object> u = U.map("stage", target, "timeline", timeline, "updatedAt", U.now());
            if (target.equals("DELIVERED") && order.get("payment") != null) {
                Map<String, Object> pay = new LinkedHashMap<>(U.asMap(order.get("payment")));
                pay.put("status", "Paid"); pay.put("paidAt", U.now());
                u.put("payment", pay);
            }
            Map<String, Object> updated = db.orders.update(U.map("id", order.get("id")), u);
            audit.log(me, "ORDER_STATUS_CHANGED", (String) order.get("id"), "Order " + order.get("id") + " status changed from \"" + order.get("stage") + "\" to \"" + target + "\". Reason/Note: "
                + (U.has(note) ? U.str(note) : U.has(reason) ? U.str(reason) : "N/A"), req.getRemoteAddr());
            return R.ok("message", "Order status updated to " + target + ".", "order", updated);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error updating order status.");
        }
    }

    @PostMapping("/orders/{id}/assign-delivery")
    public ResponseEntity<Map<String, Object>> assign(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (!U.has(b.get("deliveryBoyId"))) return R.fail(400, "Delivery partner ID is required.");
            Map<String, Object> order = findOrder(id);
            if (order == null) return R.fail(404, "Order not found.");
            String boyId = U.str(b.get("deliveryBoyId"));
            Map<String, Object> boyUser = db.users.findById(boyId);
            Map<String, Object> boy = boyUser != null
                ? U.map("id", boyUser.get("id"), "name", (U.str(boyUser.get("firstName")) + " " + U.str(boyUser.get("lastName"))).trim(),
                    "phone", U.strOr(boyUser.get("phone"), "+91 90000 00000"), "vehicle", U.strOr(boyUser.get("vehicle"), "Hero Splendor Plus"),
                    "rating", U.has(boyUser.get("rating")) ? boyUser.get("rating") : 4.9)
                : U.map("id", boyId, "name", "Assigned Partner", "phone", "+91 90000 00000", "vehicle", "Motorcycle", "rating", 4.8);
            List<Object> timeline = timelineOf(order);
            timeline.add(U.map("stage", "ASSIGNED TO DELIVERY BOY", "note", "Delivery assigned to partner: " + boy.get("name"), "updatedBy", by(me, null), "timestamp", U.now()));
            String cur = U.str(order.get("stage"));
            Map<String, Object> updated = db.orders.update(U.map("id", order.get("id")), U.map("deliveryBoy", boy,
                "stage", cur.equals("ORDER CONFIRMED") || cur.equals("ORDER PLACED") ? "ASSIGNED TO DELIVERY BOY" : order.get("stage"),
                "timeline", timeline, "updatedAt", U.now()));
            audit.log(me, "DELIVERY_ASSIGNED", (String) order.get("id"), "Assigned delivery partner " + boy.get("name") + " to order " + order.get("id"), req.getRemoteAddr());
            return R.ok("message", "Delivery successfully assigned to " + boy.get("name") + ".", "order", updated);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error assigning delivery boy.");
        }
    }

    // ---------------- deliveries ----------------
    @GetMapping("/deliveries")
    public ResponseEntity<Map<String, Object>> deliveries(@RequestParam(required = false) String status, @RequestParam(required = false) String date) {
        List<Map<String, Object>> list = db.orders.find();
        if (U.has(status)) {
            String s = status.trim().toUpperCase();
            switch (s) {
                case "UNASSIGNED" -> list.removeIf(o -> U.has(o.get("deliveryBoy")) && U.has(U.asMap(o.get("deliveryBoy")).get("name")));
                case "ACTIVE" -> list.removeIf(o -> !ACTIVE.contains(U.str(o.get("stage")).toUpperCase()));
                case "COMPLETED" -> list.removeIf(o -> !U.str(o.get("stage")).equalsIgnoreCase("DELIVERED"));
                case "FAILED" -> list.removeIf(o -> !FAILED.contains(U.str(o.get("stage")).toUpperCase()));
                default -> { }
            }
        }
        if (U.has(date)) list.removeIf(o -> !U.str(o.get("createdAt")).startsWith(date));
        newestFirst(list);
        return R.ok("count", list.size(), "deliveries", list);
    }

    @GetMapping("/deliveries/boys")
    public ResponseEntity<Map<String, Object>> boys() {
        List<Map<String, Object>> all = db.orders.find();
        List<Object> out = new ArrayList<>();
        for (Map<String, Object> boy : db.users.find(U.map("role", "DELIVERY_BOY"))) {
            String fullName = (U.str(boy.get("firstName")) + " " + U.str(boy.get("lastName"))).trim();
            List<Map<String, Object>> mine = all.stream().filter(o -> {
                Map<String, Object> d = U.asMap(o.get("deliveryBoy"));
                return U.has(o.get("deliveryBoy")) && (U.same(d.get("id"), boy.get("id")) || fullName.equals(d.get("name")));
            }).toList();
            long active = mine.stream().filter(o -> ACTIVE.contains(U.str(o.get("stage")).toUpperCase())).count();
            long done = mine.stream().filter(o -> U.str(o.get("stage")).equalsIgnoreCase("DELIVERED")).count();
            long failed = mine.stream().filter(o -> FAILED.contains(U.str(o.get("stage")).toUpperCase())).count();
            out.add(U.map("id", boy.get("id"), "firstName", boy.get("firstName"), "lastName", boy.get("lastName"), "name", fullName, "email", boy.get("email"),
                "phone", U.strOr(boy.get("phone"), "+91 90000 00000"), "vehicle", U.strOr(boy.get("vehicle"), "Hero Splendor Plus"),
                "licenseNumber", U.strOr(boy.get("licenseNumber"), "MH-46-2024-00918"), "availability", U.strOr(boy.get("availability"), "available"),
                "rating", U.has(boy.get("rating")) ? boy.get("rating") : 4.8, "activeOrders", active, "completedOrders", done, "failedOrders", failed,
                "status", U.strOr(boy.get("status"), "active")));
        }
        return R.ok("deliveryBoys", out);
    }

    @PostMapping("/deliveries/boys")
    public ResponseEntity<Map<String, Object>> addBoy(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (!U.has(b.get("firstName")) || !U.has(b.get("lastName")) || !U.has(b.get("email")) || !U.has(b.get("password"))) {
                return R.fail(400, "First name, last name, email, and password are required.");
            }
            String email = U.str(b.get("email")).trim().toLowerCase();
            if (db.users.findOne(U.map("email", email)) != null) return R.fail(400, "An account with this email already exists.");
            Map<String, Object> boy = db.users.insert(U.map("firstName", U.str(b.get("firstName")).trim(), "lastName", U.str(b.get("lastName")).trim(),
                "email", email, "phone", U.str(b.get("phone")).trim(), "password", encoder.encode(U.str(b.get("password"))), "role", "DELIVERY_BOY",
                "permissions", List.of("delivery_boy_view", "update_order_status"), "vehicle", U.strOr(b.get("vehicle"), "Hero Splendor Plus"),
                "licenseNumber", U.strOr(b.get("licenseNumber"), "MH-46-DL-1092"), "availability", "available", "rating", 5, "status", "active",
                "isVerified", true, "lastLogin", null));
            audit.log(me, "DELIVERY_BOY_ADDED", (String) boy.get("id"), "Added new delivery boy fleet partner: " + email, req.getRemoteAddr());
            return R.status(201, "message", "Delivery partner " + b.get("firstName") + " " + b.get("lastName") + " added successfully.", "deliveryBoy", boy);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error adding delivery boy.");
        }
    }

    @PutMapping("/deliveries/boys/{id}/availability")
    public ResponseEntity<Map<String, Object>> availability(@PathVariable String id, @RequestBody(required = false) Map<String, Object> b) {
        b = U.body(b);
        String a = U.str(b.get("availability"));
        if (!List.of("available", "offline", "busy").contains(a)) return R.fail(400, "Invalid availability state.");
        return R.ok("message", "Availability updated to " + a + ".", "deliveryBoy", db.users.findByIdAndUpdate(id, U.map("availability", a)));
    }

    // ---------------- delivery partner portal ----------------
    @GetMapping("/delivery/my-orders")
    public ResponseEntity<Map<String, Object>> myDeliveries(@AuthenticationPrincipal AuthUser me) {
        String name = (U.str(me.firstName()) + " " + U.str(me.lastName())).trim();
        List<Map<String, Object>> mine = db.orders.find();
        mine.removeIf(o -> {
            if (!U.has(o.get("deliveryBoy"))) return true;
            Map<String, Object> d = U.asMap(o.get("deliveryBoy"));
            return !(U.same(d.get("id"), me.id()) || name.equals(d.get("name")));
        });
        newestFirst(mine);
        return R.ok("count", mine.size(), "deliveries", mine);
    }

    @PutMapping("/delivery/orders/{orderId}/status")
    public ResponseEntity<Map<String, Object>> myDeliveryStatus(@AuthenticationPrincipal AuthUser me, @PathVariable String orderId, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            List<String> allowed = List.of("ACCEPTED", "PICKED UP", "OUT FOR DELIVERY", "DELIVERED", "FAILED");
            String target = U.str(b.get("status")).trim().toUpperCase();
            if (!allowed.contains(target)) return R.fail(400, "Invalid status. Must be one of: " + String.join(", ", allowed));
            Object reason = b.get("reason"), note = b.get("note");
            if (target.equals("FAILED") && !U.has(reason) && !U.has(note)) return R.fail(400, "A failure reason is strictly required when reporting a failed delivery.");
            Map<String, Object> order = findOrder(orderId);
            if (order == null) return R.fail(404, "Order not found.");
            String stage = target.equals("DELIVERED") ? "DELIVERED" : target.equals("FAILED") ? "DELIVERY FAILED" : target;
            List<Object> timeline = timelineOf(order);
            timeline.add(U.map("stage", stage, "note", U.has(note) ? note : U.has(reason) ? reason : "Delivery partner updated status to " + target,
                "updatedBy", by(me, "DELIVERY_BOY"), "timestamp", U.now()));
            Map<String, Object> u = U.map("timeline", timeline, "stage", stage, "updatedAt", U.now());
            if (target.equals("DELIVERED") && order.get("payment") != null) {
                Map<String, Object> pay = new LinkedHashMap<>(U.asMap(order.get("payment")));
                pay.put("status", "Paid"); pay.put("paidAt", U.now());
                u.put("payment", pay);
            }
            if (target.equals("FAILED")) u.put("failureReason", U.has(reason) ? reason : note);
            Map<String, Object> updated = db.orders.update(U.map("id", order.get("id")), u);
            audit.log(me, "DELIVERY_STATUS_UPDATED", (String) order.get("id"), "Delivery partner updated Order " + order.get("id") + " status to " + target + ". Reason: "
                + (U.has(reason) ? U.str(reason) : U.has(note) ? U.str(note) : "N/A"), req.getRemoteAddr());
            return R.ok("message", "Order status updated to " + target + ".", "order", updated);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error updating delivery status.");
        }
    }
}
