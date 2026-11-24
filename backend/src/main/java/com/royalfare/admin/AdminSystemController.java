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
import java.util.List;
import java.util.Map;

/** Admin: restaurant settings, review moderation and audit logs; plus the public settings/review endpoints. */
@RestController
public class AdminSystemController {
    private final Db db;
    private final AuditService audit;

    public AdminSystemController(Db db, AuditService audit) { this.db = db; this.audit = audit; }

    private static Instant ts(Object v) {
        try { return Instant.parse(U.str(v)); } catch (Exception e) { return Instant.EPOCH; }
    }

    // ---- settings (admin + public) ----
    @GetMapping({"/api/admin/settings", "/api/public/settings"})
    public ResponseEntity<Map<String, Object>> settings() {
        Map<String, Object> s = db.settings.findOne(U.map("key", "general"));
        if (s == null) {
            s = db.settings.insert(U.map("key", "general", "restaurantName", "CRAV", "tagline", "From Craving to Doorstep.",
                "openingHours", "Every Day 11:00 AM to 11:00 PM", "phone", "+91 90000 00000", "email", "hello@crav.example",
                "address", "Online Demonstration Platform (College Software Project)", "currency", "\u20B9", "deliveryFee", 40,
                "taxPercent", 5, "minOrderAmount", 99, "announcement", "Welcome to CRAV! Enjoy fresh, hot food delivered to your doorstep."));
        }
        return R.ok("settings", s);
    }

    @PutMapping("/api/admin/settings")
    public ResponseEntity<Map<String, Object>> updateSettings(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            Map<String, Object> payload = new java.util.LinkedHashMap<>();
            for (String k : List.of("openingHours", "phone", "email", "address", "announcement")) if (b.containsKey(k)) payload.put(k, U.str(b.get(k)).trim());
            for (String k : List.of("deliveryFee", "taxPercent", "minOrderAmount")) if (b.containsKey(k)) payload.put(k, U.clean(U.num(b.get(k))));
            Map<String, Object> cur = db.settings.findOne(U.map("key", "general"));
            Map<String, Object> updated;
            if (cur != null) updated = db.settings.findByIdAndUpdate((String) cur.get("id"), payload);
            else { Map<String, Object> d = U.map("key", "general"); d.putAll(payload); updated = db.settings.insert(d); }
            audit.log(me, "SETTINGS_UPDATED", (String) updated.get("id"), "Updated general restaurant configuration", req.getRemoteAddr());
            return R.ok("message", "Restaurant settings updated successfully.", "settings", updated);
        } catch (Exception e) {
            return R.fail(500, "Server error updating settings.");
        }
    }

    // ---- reviews ----
    @GetMapping("/api/admin/reviews")
    public ResponseEntity<Map<String, Object>> reviews(@RequestParam(required = false) String status, @RequestParam(required = false) String rating) {
        List<Map<String, Object>> list = db.reviews.find();
        if (U.has(status) && !"all".equals(status)) list.removeIf(r -> !U.strOr(r.get("status"), "pending").equalsIgnoreCase(status));
        if (U.has(rating)) list.removeIf(r -> U.num(r.get("rating")) != U.num(rating));
        list.sort(Comparator.comparing((Map<String, Object> r) -> ts(r.get("createdAt"))).reversed());
        return R.ok("count", list.size(), "reviews", list);
    }

    @PutMapping("/api/admin/reviews/{id}/moderate")
    public ResponseEntity<Map<String, Object>> moderate(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (db.reviews.findById(id) == null) return R.fail(404, "Review not found.");
            Map<String, Object> payload = new java.util.LinkedHashMap<>();
            if (U.has(b.get("status"))) payload.put("status", b.get("status"));
            if (b.containsKey("reply")) {
                payload.put("adminReply", U.map("text", U.str(b.get("reply")).trim(), "repliedBy", U.str(me.firstName()) + " " + U.str(me.lastName()), "timestamp", U.now()));
            }
            Map<String, Object> updated = db.reviews.findByIdAndUpdate(id, payload);
            audit.log(me, "REVIEW_MODERATED", id, "Review #" + id + " moderated. Status=" + updated.get("status"), req.getRemoteAddr());
            return R.ok("message", "Review moderated successfully.", "review", updated);
        } catch (Exception e) {
            return R.fail(500, "Server error moderating review.");
        }
    }

    @DeleteMapping("/api/admin/reviews/{id}")
    public ResponseEntity<Map<String, Object>> deleteReview(@PathVariable String id) {
        db.reviews.findByIdAndDelete(id);
        return R.ok("message", "Review removed.");
    }

    @PostMapping("/api/public/reviews")
    public ResponseEntity<Map<String, Object>> submitReview(@RequestBody(required = false) Map<String, Object> b) {
        try {
            b = U.body(b);
            if (!U.has(b.get("name")) || !U.has(b.get("rating")) || !U.has(b.get("comment"))) return R.fail(400, "Name, rating, and comment are required.");
            double rating = Math.min(5, Math.max(1, U.num(b.get("rating"))));
            Map<String, Object> review = db.reviews.insert(U.map("name", U.str(b.get("name")).trim(), "rating", U.clean(rating),
                "comment", U.str(b.get("comment")).trim(), "orderId", U.has(b.get("orderId")) ? b.get("orderId") : null,
                "status", "pending", "adminReply", null));
            return R.status(201, "message", "Thank you for your review! It will be visible after moderation.", "review", review);
        } catch (Exception e) {
            return R.fail(500, "Server error submitting review.");
        }
    }

    // ---- audit logs ----
    @GetMapping("/api/admin/audit-logs")
    public ResponseEntity<Map<String, Object>> auditLogs(@RequestParam(required = false) String action, @RequestParam(required = false) String search,
                                                         @RequestParam(defaultValue = "1") String page, @RequestParam(defaultValue = "50") String limit) {
        List<Map<String, Object>> logs = db.auditLogs.find();
        if (U.has(action) && !"all".equals(action)) logs.removeIf(l -> !U.str(l.get("action")).equalsIgnoreCase(action));
        if (U.has(search) && !search.isBlank()) {
            String q = search.trim().toLowerCase();
            logs.removeIf(l -> {
                Map<String, Object> a = U.asMap(l.get("actor"));
                return !(U.str(a.get("name")).toLowerCase().contains(q) || U.str(a.get("email")).toLowerCase().contains(q)
                    || U.str(l.get("details")).toLowerCase().contains(q) || U.str(l.get("action")).toLowerCase().contains(q));
            });
        }
        logs.sort(Comparator.comparing((Map<String, Object> l) -> ts(l.get("timestamp"))).reversed());
        int total = logs.size();
        int pageNum = Math.max(1, parseInt(page, 1));
        int limitNum = Math.max(1, Math.min(200, parseInt(limit, 50)));
        int start = Math.min((pageNum - 1) * limitNum, total);
        List<Map<String, Object>> paginated = new ArrayList<>(logs.subList(start, Math.min(total, start + limitNum)));
        return R.ok("total", total, "page", pageNum, "totalPages", Math.max(1, (int) Math.ceil(total / (double) limitNum)), "logs", paginated);
    }

    private static int parseInt(String s, int d) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return d; }
    }
}
