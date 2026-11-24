package com.royalfare.web;

import com.royalfare.db.Db;
import com.royalfare.security.AuthUser;
import com.royalfare.service.AuditService;
import com.royalfare.service.DeliveryBoyCatalog;
import com.royalfare.util.U;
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

/** Customer orders: place, sync from device, track. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private record Stage(String key, String title, String text, int sec) {}
    private static final List<Stage> STAGES = List.of(
        new Stage("confirmed", "Order Confirmed", "We have received and confirmed your order.", 0),
        new Stage("preparing", "Preparing Your Food", "Fresh ingredients are being prepared by the chef.", 20),
        new Stage("packed", "Food Packed", "Your meal is carefully packed with tamper-proof seal.", 45),
        new Stage("out_for_delivery", "Out for Delivery", "Your delivery partner has picked up your order.", 80),
        new Stage("arriving_soon", "Arriving Soon", "Delivery partner is within 5 minutes of your location.", 130),
        new Stage("delivered", "Delivered", "Delivered! Enjoy your delicious CRAV meal.", 190));

    private final Db db;
    private final AuditService audit;
    private final DeliveryBoyCatalog boys;

    public OrderController(Db db, AuditService audit, DeliveryBoyCatalog boys) { this.db = db; this.audit = audit; this.boys = boys; }

    public static Map<String, Object> calculateStage(Object createdAt) {
        long elapsed = Math.floorDiv(System.currentTimeMillis() - Instant.parse(U.str(createdAt)).toEpochMilli(), 1000L);
        int idx = 0;
        for (int i = 0; i < STAGES.size(); i++) if (elapsed >= STAGES.get(i).sec()) idx = i;
        List<Object> stages = new ArrayList<>();
        for (int i = 0; i < STAGES.size(); i++) {
            Stage s = STAGES.get(i);
            stages.add(U.map("key", s.key(), "title", s.title(), "text", s.text(), "sec", s.sec(), "completed", i <= idx, "active", i == idx));
        }
        return U.map("stageIndex", idx, "currentStage", STAGES.get(idx).title(), "currentText", STAGES.get(idx).text(), "elapsedSec", elapsed, "stages", stages);
    }

    private static List<Object> normalizeItems(Object raw) {
        List<Object> out = new ArrayList<>();
        for (Map<String, Object> it : U.asMaps(raw)) {
            double price = U.num(it.get("price")), qty = U.has(it.get("qty")) ? U.num(it.get("qty")) : U.num(it.get("quantity"));
            out.add(U.map("id", it.get("id"), "name", U.has(it.get("name")) ? it.get("name") : U.strOr(it.get("title"), "CRAV Item"),
                "price", U.clean(price), "qty", qty == 0 ? 1 : U.clean(qty),
                "img", U.has(it.get("img")) ? it.get("img") : U.strOr(it.get("image"), "assets/models/menu/bbq-chicken-pizza.png")));
        }
        return out;
    }

    private Map<String, Object> findOrder(String id) {
        Map<String, Object> o = db.orders.findById(id);
        return o != null ? o : db.orders.findOne(U.map("id", id));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            List<Object> rawItems = U.asList(b.get("items"));
            if (rawItems.isEmpty() || b.get("total") == null) return R.fail(400, "Invalid order data. Cart cannot be empty.");
            String orderId = U.has(b.get("id")) && !U.str(b.get("id")).isBlank() ? U.str(b.get("id")).trim() : "CRV" + U.randomInt(100000, 1000000);
            Map<String, Object> existing = findOrder(orderId);
            if (existing != null) return R.ok("message", "Order already exists in database.", "order", existing);

            Object assigned = U.has(b.get("deliveryBoy")) ? b.get("deliveryBoy") : boys.forOrder(orderId);
            Map<String, Object> c = U.asMap(b.get("customer"));
            String userId = me != null ? me.id() : (U.has(c.get("userId")) ? U.str(c.get("userId")) : null);
            Map<String, Object> pay = U.asMap(b.get("payment"));
            boolean isPaid = "paid".equalsIgnoreCase(U.str(pay.get("status")));
            String cname = U.str(c.get("name"));
            String firstName = U.has(c.get("firstName")) ? U.str(c.get("firstName")) : (!cname.isEmpty() ? cname.split(" ")[0] : "Guest");
            String lastName = U.has(c.get("lastName")) ? U.str(c.get("lastName")) : (cname.contains(" ") ? cname.substring(cname.indexOf(' ') + 1) : "");
            String method = U.strOr(pay.get("method"), "Cash on Delivery");
            String now = U.now();

            Map<String, Object> customer = U.map("firstName", firstName, "lastName", lastName,
                "name", U.has(c.get("name")) ? c.get("name") : (firstName + " " + (U.has(c.get("lastName")) ? c.get("lastName") : "")).trim(),
                "email", U.has(c.get("email")) ? c.get("email") : (me != null && me.email() != null ? me.email() : "guest@crav.example"),
                "phone", U.strOr(c.get("phone"), "+91 90000 00000"), "address", U.strOr(c.get("address"), "Delivery Address"),
                "address2", U.strOr(c.get("address2"), ""), "state", U.strOr(c.get("state"), "Maharashtra"), "zip", U.strOr(c.get("zip"), "400001"));
            Map<String, Object> payment = U.map("method", method, "status", U.strOr(pay.get("status"), "Pay on delivery"),
                "isDemo", pay.containsKey("isDemo") ? pay.get("isDemo") : method.contains("QR"),
                "transactionId", U.has(pay.get("transactionId")) ? pay.get("transactionId") : null, "paidAt", isPaid ? now : null);
            String stage = isPaid ? "ORDER CONFIRMED" : "ORDER PLACED";
            Map<String, Object> order = U.map("id", orderId, "userId", userId, "isGuest", userId == null, "items", normalizeItems(rawItems),
                "subtotal", U.clean(U.num(b.get("subtotal"))), "discount", U.clean(U.num(b.get("discount"))),
                "delivery", U.clean(U.num(b.get("delivery"))), "total", U.clean(U.num(b.get("total"))), "coupon", U.strOr(b.get("coupon"), ""),
                "customer", customer, "payment", payment, "deliveryBoy", assigned, "stage", stage, "stageIndex", 0,
                "createdAt", now, "updatedAt", now,
                "statusHistory", List.of(U.map("stage", stage, "timestamp", now, "note", "Customer placed order online")));
            db.orders.insert(order);
            AuthUser actor = me != null ? me : new AuthUser(null, (String) customer.get("email"), firstName, lastName, null, "CUSTOMER", List.of(), "active", null);
            audit.log(actor, "ORDER_PLACED", orderId, "Customer placed order #" + orderId + " for \u20B9" + U.clean(U.num(order.get("total"))) + " (" + method + ")", req.getRemoteAddr());
            return R.status(201, "message", "Order created and synced to server successfully.", "order", order);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error saving order.");
        }
    }

    @PostMapping("/sync-local")
    public ResponseEntity<Map<String, Object>> syncLocal(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b) {
        try {
            b = U.body(b);
            if (!(b.get("orders") instanceof List)) return R.fail(400, "Invalid orders array");
            int synced = 0;
            for (Map<String, Object> raw : U.asMaps(b.get("orders"))) {
                if (!U.has(raw.get("id"))) continue;
                String id = U.str(raw.get("id"));
                if (findOrder(id) != null) continue;
                String created = U.has(raw.get("placedAt")) ? Instant.ofEpochMilli((long) U.num(raw.get("placedAt"))).toString() : U.now();
                db.orders.insert(U.map("id", id, "userId", me != null ? me.id() : null, "isGuest", me == null,
                    "items", normalizeItems(raw.get("items")), "subtotal", U.clean(U.num(raw.get("subtotal"))),
                    "discount", U.clean(U.num(raw.get("discount"))), "delivery", U.clean(U.num(raw.get("delivery"))),
                    "total", U.clean(U.num(raw.get("total"))), "coupon", U.strOr(raw.get("coupon"), ""),
                    "customer", U.has(raw.get("customer")) ? raw.get("customer") : new LinkedHashMap<>(),
                    "payment", U.has(raw.get("payment")) ? raw.get("payment") : U.map("method", "Cash on Delivery", "status", "Pay on delivery"),
                    "deliveryBoy", U.has(raw.get("deliveryBoy")) ? raw.get("deliveryBoy") : boys.forOrder(id),
                    "stage", U.strOr(raw.get("stage"), "ORDER CONFIRMED"), "stageIndex", 0, "createdAt", created, "updatedAt", U.now(),
                    "statusHistory", List.of(U.map("stage", "ORDER PLACED", "timestamp", created, "note", "Synced from customer device"))));
                synced++;
            }
            return R.ok("syncedCount", synced, "totalOrders", db.orders.count());
        } catch (Exception e) {
            return R.fail(500, "Error syncing local orders.");
        }
    }

    @GetMapping("/my-orders")
    public ResponseEntity<Map<String, Object>> myOrders(@AuthenticationPrincipal AuthUser me) {
        List<Map<String, Object>> orders = db.orders.find(U.map("userId", me.id()));
        orders.sort(Comparator.comparing((Map<String, Object> o) -> Instant.parse(U.str(o.get("createdAt")))).reversed());
        List<Object> out = new ArrayList<>();
        for (Map<String, Object> o : orders) {
            Map<String, Object> m = new LinkedHashMap<>(o);
            m.put("tracking", calculateStage(o.get("createdAt")));
            out.add(m);
        }
        return R.ok("orders", out);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable String id) {
        Map<String, Object> order = findOrder(id);
        if (order == null) return R.fail(404, "Order not found.");
        Map<String, Object> m = new LinkedHashMap<>(order);
        m.put("tracking", calculateStage(order.get("createdAt")));
        return R.ok("order", m);
    }
}
