package com.royalfare.web;

import com.royalfare.db.Db;
import com.royalfare.security.AuthUser;
import com.royalfare.service.DeliveryBoyCatalog;
import com.royalfare.service.QrService;
import com.royalfare.util.U;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Demo UPI-QR payment: the desktop shows a QR code, the phone opens pay-mobile.html and completes it. */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final Db db;
    private final QrService qr;
    private final DeliveryBoyCatalog boys;
    private final String baseUrlProp;
    /** Active payment sessions for instant polling sync. */
    private final Map<String, Map<String, Object>> sessions = new ConcurrentHashMap<>();

    public PaymentController(Db db, QrService qr, DeliveryBoyCatalog boys, @Value("${app.base-url:}") String baseUrlProp) {
        this.db = db; this.qr = qr; this.boys = boys; this.baseUrlProp = baseUrlProp;
    }

    static String baseUrl(String configured, HttpServletRequest req) {
        if (configured != null && !configured.isBlank()) return configured;
        String scheme = "https".equals(req.getScheme()) ? "https" : "http";
        String host = req.getHeader("Host");
        return scheme + "://" + (host == null || host.isBlank() ? "localhost:5000" : host);
    }

    private Map<String, Object> findOrder(String id) {
        Map<String, Object> o = db.orders.findById(id);
        return o != null ? o : db.orders.findOne(U.map("id", id));
    }

    @PostMapping("/create-demo-qr")
    public ResponseEntity<Map<String, Object>> createDemoQr(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (U.asList(b.get("items")).isEmpty() || !U.has(b.get("total"))) return R.fail(400, "Invalid order data. Cart cannot be empty.");
            String orderId = "CRV-DEMO-" + U.randomInt(100000, 1000000);
            Object boy = boys.forOrder(orderId);
            Object total = b.get("total");
            String totalText = U.isNum(total) ? String.valueOf(U.clean(U.num(total))) : U.str(total);
            String mobilePayUrl = baseUrl(baseUrlProp, req) + "/pay-mobile.html?orderId=" + orderId + "&amount=" + URLEncoder.encode(totalText, StandardCharsets.UTF_8);
            String qrCode = qr.generateQrDataUrl(mobilePayUrl);
            db.orders.insert(U.map("id", orderId, "userId", me != null ? me.id() : null, "isGuest", me == null, "items", b.get("items"),
                "subtotal", U.clean(U.num(b.get("subtotal"))), "discount", U.clean(U.num(b.get("discount"))),
                "delivery", U.clean(U.num(b.get("delivery"))), "total", U.clean(U.num(total)), "coupon", U.strOr(b.get("coupon"), ""),
                "customer", U.has(b.get("customer")) ? b.get("customer") : U.map(),
                "payment", U.map("method", "CRAV Demo QR Payment", "status", "Pending", "transactionId", null, "paidAt", null, "isDemo", true),
                "deliveryBoy", boy, "stage", "Order Confirmed", "stageIndex", 0, "createdAt", U.now()));
            sessions.put(orderId, U.map("status", "Pending", "orderId", orderId, "amount", total, "transactionId", null, "deliveryBoy", boy, "updatedAt", System.currentTimeMillis()));
            return R.ok("orderId", orderId, "total", total, "status", "Pending", "qrCodeDataUrl", qrCode, "mobilePayUrl", mobilePayUrl,
                "deliveryBoy", boy, "instructions", "Scan this QR code using Google Lens or your preferred mobile QR scanner.");
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error generating payment QR.");
        }
    }

    @GetMapping("/status/{orderId}")
    public ResponseEntity<Map<String, Object>> status(@PathVariable String orderId) {
        Map<String, Object> s = sessions.get(orderId);
        if (s != null) return R.ok("orderId", orderId, "status", s.get("status"), "transactionId", s.get("transactionId"), "isDemo", true);
        Map<String, Object> order = findOrder(orderId);
        if (order == null) return R.fail(404, "Order not found.");
        Map<String, Object> pay = U.asMap(order.get("payment"));
        return R.ok("orderId", orderId, "status", pay.get("status"), "transactionId", pay.get("transactionId"), "isDemo", true);
    }

    @PostMapping("/complete-demo-payment")
    public ResponseEntity<Map<String, Object>> complete(@RequestBody(required = false) Map<String, Object> b) {
        try {
            b = U.body(b);
            if (!U.has(b.get("orderId"))) return R.fail(400, "Order ID is required.");
            String orderId = U.str(b.get("orderId"));
            Map<String, Object> order = findOrder(orderId);
            if (order == null) return R.fail(404, "Order not found.");
            String txn = "TXN-DEMO-" + Long.toString(System.currentTimeMillis(), 36).toUpperCase(Locale.ROOT) + "-" + U.randomInt(1000, 10000);
            String paidAt = U.now();
            db.orders.update(U.map("id", orderId), U.map("payment", U.map("method", "CRAV Demo QR Payment", "status", "Successful",
                "transactionId", txn, "paidAt", paidAt, "isDemo", true), "stage", "Order Confirmed", "stageIndex", 0));
            sessions.put(orderId, U.map("status", "Successful", "orderId", orderId, "amount", order.get("total"), "transactionId", txn, "updatedAt", System.currentTimeMillis()));
            return R.ok("message", "Demo payment completed successfully!", "orderId", orderId, "transactionId", txn,
                "status", "Successful", "amount", order.get("total"), "paidAt", paidAt);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error processing payment.");
        }
    }

    @GetMapping("/order-details/{orderId}")
    public ResponseEntity<Map<String, Object>> details(@PathVariable String orderId) {
        Map<String, Object> order = findOrder(orderId);
        if (order == null) return R.fail(404, "Order not found.");
        Map<String, Object> pay = U.asMap(order.get("payment")), c = U.asMap(order.get("customer"));
        String name = (U.str(c.get("firstName")) + " " + U.str(c.get("lastName"))).trim();
        return R.ok("order", U.map("id", order.get("id"), "items", order.get("items"), "total", order.get("total"),
            "subtotal", order.get("subtotal"), "discount", order.get("discount"), "delivery", order.get("delivery"),
            "status", pay.get("status"), "transactionId", pay.get("transactionId"), "isDemo", true,
            "customerName", name.isEmpty() ? "Guest Customer" : name));
    }
}
