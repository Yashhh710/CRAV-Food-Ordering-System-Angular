package com.royalfare.admin;

import com.royalfare.db.Db;
import com.royalfare.util.U;
import com.royalfare.web.R;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Dashboard overview and sales report. */
@RestController
@RequestMapping("/api/admin")
public class AdminReportController {
    private static final List<String> CLOSED = List.of("CANCELLED", "REJECTED");
    private final Db db;

    public AdminReportController(Db db) { this.db = db; }

    private static String stage(Map<String, Object> o) { return U.str(o.get("stage")).toUpperCase(); }
    private static boolean isCollected(Map<String, Object> o) {
        return List.of("DELIVERED", "PAID").contains(stage(o)) || "Paid".equals(U.asMap(o.get("payment")).get("status"));
    }
    private static double sum(List<Map<String, Object>> l) { return l.stream().mapToDouble(o -> U.num(o.get("total"))).sum(); }
    private static Instant ts(Object v) { try { return Instant.parse(U.str(v)); } catch (Exception e) { return Instant.EPOCH; } }

    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> overview() {
        try {
            List<Map<String, Object>> orders = db.orders.find(), users = db.users.find(), reservations = db.reservations.find();
            String today = LocalDate.now(ZoneOffset.UTC).toString();
            List<Map<String, Object>> todayOrders = orders.stream().filter(o -> U.str(o.get("createdAt")).startsWith(today)).toList();

            double totalCollected = sum(orders.stream().filter(AdminReportController::isCollected).toList());
            double todayCollected = sum(todayOrders.stream().filter(AdminReportController::isCollected).toList());
            double totalVolume = sum(orders.stream().filter(o -> !CLOSED.contains(stage(o))).toList());
            double todayVolume = sum(todayOrders.stream().filter(o -> !CLOSED.contains(stage(o))).toList());
            double totalRevenue = totalCollected > 0 ? totalCollected : totalVolume;
            double todayRevenue = todayCollected > 0 ? todayCollected : todayVolume;

            Map<String, Object> counts = U.map("total", orders.size(), "today", todayOrders.size(),
                "pending", orders.stream().filter(o -> List.of("ORDER PLACED", "PENDING").contains(stage(o))).count(),
                "confirmed", orders.stream().filter(o -> stage(o).equals("ORDER CONFIRMED")).count(),
                "preparing", orders.stream().filter(o -> stage(o).equals("PREPARING")).count(),
                "ready", orders.stream().filter(o -> stage(o).equals("READY FOR PICKUP")).count(),
                "outForDelivery", orders.stream().filter(o -> List.of("ASSIGNED TO DELIVERY BOY", "PICKED UP", "OUT FOR DELIVERY").contains(stage(o))).count(),
                "delivered", orders.stream().filter(o -> stage(o).equals("DELIVERED")).count(),
                "cancelled", orders.stream().filter(o -> CLOSED.contains(stage(o))).count());

            long customers = users.stream().filter(u -> !U.has(u.get("role")) || U.str(u.get("role")).equalsIgnoreCase("customer")).count();
            long activeBoys = users.stream().filter(u -> U.str(u.get("role")).equalsIgnoreCase("DELIVERY_BOY") && !"offline".equals(u.get("availability"))).count();
            long pendingRes = reservations.stream().filter(r -> U.strOr(r.get("status"), "pending").equalsIgnoreCase("pending")).count();
            long lowStock = db.inventory.find().stream().filter(i -> U.num(i.get("quantity")) <= U.num(i.get("minThreshold"))).count();

            List<Object> last7 = new ArrayList<>();
            DateTimeFormatter label = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US);
            for (int i = 6; i >= 0; i--) {
                ZonedDateTime d = ZonedDateTime.now(ZoneOffset.UTC).minusDays(i);
                String key = d.toLocalDate().toString();
                List<Map<String, Object>> dayOrders = orders.stream().filter(o -> U.str(o.get("createdAt")).startsWith(key)).toList();
                double rev = sum(dayOrders.stream().filter(o -> !CLOSED.contains(stage(o))).toList());
                last7.add(U.map("date", key, "label", d.format(label), "orders", dayOrders.size(), "revenue", Math.round(rev)));
            }

            Map<String, Map<String, Object>> tally = new LinkedHashMap<>();
            for (Map<String, Object> o : orders) {
                for (Map<String, Object> it : U.asMaps(o.get("items"))) {
                    String name = U.has(it.get("name")) ? U.str(it.get("name")) : U.strOr(it.get("title"), "Special Item");
                    Map<String, Object> t = tally.computeIfAbsent(name, k -> U.map("name", name, "count", 0.0, "revenue", 0.0, "image", U.str(it.get("image"))));
                    double q = U.num(it.get("quantity")) != 0 ? U.num(it.get("quantity")) : 1;
                    t.put("count", (double) t.get("count") + q);
                    t.put("revenue", (double) t.get("revenue") + U.num(it.get("price")) * q);
                }
            }
            List<Map<String, Object>> popular = new ArrayList<>(tally.values());
            popular.sort(Comparator.comparingDouble((Map<String, Object> m) -> (double) m.get("count")).reversed());
            List<Object> top = new ArrayList<>();
            for (Map<String, Object> m : popular.subList(0, Math.min(5, popular.size()))) {
                top.add(U.map("name", m.get("name"), "count", U.clean((double) m.get("count")), "revenue", U.clean((double) m.get("revenue")), "image", m.get("image")));
            }
            if (top.isEmpty()) {
                List<Map<String, Object>> products = db.products.find();
                for (Map<String, Object> p : products.subList(0, Math.min(5, products.size()))) top.add(U.map("name", p.get("name"), "count", 0, "revenue", 0, "image", p.get("image")));
            }

            List<Map<String, Object>> sortedOrders = new ArrayList<>(orders);
            sortedOrders.sort(Comparator.comparing((Map<String, Object> o) -> ts(o.get("createdAt"))).reversed());
            List<Map<String, Object>> logs = db.auditLogs.find();
            logs.sort(Comparator.comparing((Map<String, Object> l) -> ts(l.get("timestamp"))).reversed());

            return R.ok("metrics", U.map("totalRevenue", Math.round(totalRevenue), "todayRevenue", Math.round(todayRevenue), "counts", counts,
                    "registeredCustomers", customers, "activeDeliveryBoys", activeBoys, "pendingReservations", pendingRes, "lowStockAlerts", lowStock),
                "charts", U.map("salesTrend", last7), "popularProducts", top,
                "recentOrders", new ArrayList<>(sortedOrders.subList(0, Math.min(6, sortedOrders.size()))),
                "recentAudit", new ArrayList<>(logs.subList(0, Math.min(6, logs.size()))));
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error compiling dashboard overview.");
        }
    }

    @GetMapping("/reports/sales")
    public ResponseEntity<Map<String, Object>> sales(@RequestParam(defaultValue = "monthly") String period, @RequestParam(required = false) String startDate,
                                                     @RequestParam(required = false) String endDate) {
        try {
            List<Map<String, Object>> filtered = db.orders.find();
            if (U.has(startDate) && U.has(endDate)) {
                filtered.removeIf(o -> {
                    String d = U.str(o.get("createdAt")).split("T")[0];
                    return d.compareTo(startDate) < 0 || d.compareTo(endDate) > 0;
                });
            }
            Map<String, Map<String, Object>> groups = new LinkedHashMap<>();
            for (Map<String, Object> o : filtered) {
                ZonedDateTime created = U.has(o.get("createdAt")) ? ZonedDateTime.ofInstant(ts(o.get("createdAt")), ZoneOffset.UTC) : ZonedDateTime.now(ZoneOffset.UTC);
                String key = created.toLocalDate().toString();
                if (period.equals("monthly")) key = String.format("%d-%02d", created.getYear(), created.getMonthValue());
                else if (period.equals("weekly")) key = String.format("%d-%02d (W%d)", created.getYear(), created.getMonthValue(), (int) Math.ceil(created.getDayOfMonth() / 7.0));
                Map<String, Object> g = groups.computeIfAbsent(key, k -> U.map("period", k, "ordersCount", 0, "deliveredCount", 0, "cancelledCount", 0, "totalSales", 0.0, "collectedRevenue", 0.0));
                g.put("ordersCount", (int) g.get("ordersCount") + 1);
                String st = stage(o);
                if (st.equals("DELIVERED")) g.put("deliveredCount", (int) g.get("deliveredCount") + 1);
                if (CLOSED.contains(st)) g.put("cancelledCount", (int) g.get("cancelledCount") + 1);
                double total = U.num(o.get("total"));
                g.put("totalSales", (double) g.get("totalSales") + total);
                if ("Paid".equals(U.asMap(o.get("payment")).get("status")) || st.equals("DELIVERED")) g.put("collectedRevenue", (double) g.get("collectedRevenue") + total);
            }
            List<Object> rows = new ArrayList<>();
            List<Map<String, Object>> sorted = new ArrayList<>(groups.values());
            sorted.sort((a, b) -> ((String) b.get("period")).compareTo((String) a.get("period")));
            for (Map<String, Object> g : sorted) {
                rows.add(U.map("period", g.get("period"), "ordersCount", g.get("ordersCount"), "deliveredCount", g.get("deliveredCount"),
                    "cancelledCount", g.get("cancelledCount"), "totalSales", U.clean((double) g.get("totalSales")), "collectedRevenue", U.clean((double) g.get("collectedRevenue"))));
            }
            return R.ok("period", period, "totalOrders", filtered.size(), "report", rows);
        } catch (Exception e) {
            return R.fail(500, "Server error generating sales report.");
        }
    }
}
