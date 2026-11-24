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
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Menu catalogue (products, categories), coupons, and the public menu / coupon-validation endpoints. */
@RestController
public class AdminCatalogController {
    private final Db db;
    private final AuditService audit;

    public AdminCatalogController(Db db, AuditService audit) { this.db = db; this.audit = audit; }

    private static int toInt(String s, int d) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return d; } }
    private static String price(Object v) { return String.valueOf(U.clean(U.num(v))); }
    private static Instant ts(Object v) { try { return Instant.parse(U.str(v)); } catch (Exception e) { return Instant.EPOCH; } }

    // ---------------- products ----------------
    @GetMapping("/api/admin/products")
    public ResponseEntity<Map<String, Object>> products(@RequestParam(required = false) String categoryId, @RequestParam(required = false) String search,
        @RequestParam(required = false) String isAvailable, @RequestParam(required = false) String isVeg,
        @RequestParam(defaultValue = "1") String page, @RequestParam(defaultValue = "50") String limit) {
        List<Map<String, Object>> list = db.products.find();
        if (U.has(categoryId) && !"all".equals(categoryId)) list.removeIf(p -> !categoryId.equals(p.get("categoryId")));
        if (U.has(search) && !search.isBlank()) {
            String q = search.trim().toLowerCase();
            list.removeIf(p -> !(U.str(p.get("name")).toLowerCase().contains(q) || U.str(p.get("description")).toLowerCase().contains(q)));
        }
        if (U.has(isAvailable)) { boolean v = "true".equals(isAvailable); list.removeIf(p -> !Boolean.valueOf(v).equals(p.get("isAvailable"))); }
        if (U.has(isVeg)) { boolean v = "true".equals(isVeg); list.removeIf(p -> !Boolean.valueOf(v).equals(p.get("isVeg"))); }
        int total = list.size(), pageNum = Math.max(1, toInt(page, 1)), limitNum = Math.max(1, Math.min(200, toInt(limit, 50)));
        int start = Math.min((pageNum - 1) * limitNum, total);
        return R.ok("total", total, "page", pageNum, "totalPages", Math.max(1, (int) Math.ceil(total / (double) limitNum)),
            "products", new ArrayList<>(list.subList(start, Math.min(total, start + limitNum))));
    }

    private Map<String, Object> category(String id) {
        Map<String, Object> c = db.categories.findById(id);
        return c != null ? c : db.categories.findOne(U.map("id", id));
    }

    @PostMapping("/api/admin/products")
    public ResponseEntity<Map<String, Object>> createProduct(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            Object categoryId = U.has(b.get("categoryId")) ? b.get("categoryId") : b.get("category");
            if (!U.has(b.get("name")) || !U.has(categoryId) || !b.containsKey("price")) return R.fail(400, "Product name, category and price are required.");
            Map<String, Object> cat = category(U.str(categoryId));
            String categoryName = cat != null ? U.str(cat.get("name")) : U.str(categoryId);
            Map<String, Object> p = db.products.insert(U.map("name", U.str(b.get("name")).trim(), "categoryId", categoryId, "categoryName", categoryName,
                "price", U.clean(U.num(b.get("price"))), "description", U.str(b.get("description")).trim(),
                "image", U.strOr(b.get("image"), "assets/models/menu/bbq-chicken-pizza.png"), "isVeg", U.has(b.get("isVeg")),
                "stockQuantity", b.containsKey("stockQuantity") ? U.clean(U.num(b.get("stockQuantity"))) : 50,
                "isAvailable", b.containsKey("isAvailable") ? U.has(b.get("isAvailable")) : true,
                "isFeatured", U.has(b.get("isFeatured")), "isPopular", U.has(b.get("isPopular"))));
            audit.log(me, "PRODUCT_CREATED", (String) p.get("id"), "Created new menu product: " + p.get("name") + " (\u20B9" + price(p.get("price")) + ") in category " + categoryName, req.getRemoteAddr());
            return R.status(201, "message", "Product created successfully.", "product", p);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error creating product.");
        }
    }

    @PutMapping("/api/admin/products/{id}")
    public ResponseEntity<Map<String, Object>> updateProduct(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (db.products.findById(id) == null) return R.fail(404, "Product not found.");
            Map<String, Object> u = new LinkedHashMap<>();
            if (U.has(b.get("name"))) u.put("name", U.str(b.get("name")).trim());
            if (b.containsKey("price")) u.put("price", U.clean(U.num(b.get("price"))));
            if (b.containsKey("description")) u.put("description", U.str(b.get("description")).trim());
            if (b.containsKey("image")) u.put("image", U.str(b.get("image")).trim());
            if (b.containsKey("isVeg")) u.put("isVeg", U.has(b.get("isVeg")));
            if (b.containsKey("stockQuantity")) u.put("stockQuantity", U.clean(U.num(b.get("stockQuantity"))));
            if (b.containsKey("isAvailable")) u.put("isAvailable", U.has(b.get("isAvailable")));
            if (b.containsKey("isFeatured")) u.put("isFeatured", U.has(b.get("isFeatured")));
            if (b.containsKey("isPopular")) u.put("isPopular", U.has(b.get("isPopular")));
            Object categoryId = U.has(b.get("categoryId")) ? b.get("categoryId") : b.get("category");
            if (U.has(categoryId)) {
                u.put("categoryId", categoryId);
                Map<String, Object> cat = category(U.str(categoryId));
                if (cat != null) u.put("categoryName", cat.get("name"));
            }
            Map<String, Object> p = db.products.findByIdAndUpdate(id, u);
            audit.log(me, "PRODUCT_UPDATED", id, "Updated product " + p.get("name") + ": Price=\u20B9" + price(p.get("price")) + ", Stock=" + p.get("stockQuantity") + ", Available=" + p.get("isAvailable"), req.getRemoteAddr());
            return R.ok("message", "Product updated successfully.", "product", p);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error updating product.");
        }
    }

    @DeleteMapping("/api/admin/products/{id}")
    public ResponseEntity<Map<String, Object>> deleteProduct(@AuthenticationPrincipal AuthUser me, @PathVariable String id, HttpServletRequest req) {
        Map<String, Object> p = db.products.findById(id);
        if (p == null) return R.fail(404, "Product not found.");
        db.products.findByIdAndDelete(id);
        audit.log(me, "PRODUCT_DELETED", id, "Deleted product: " + p.get("name") + " (" + p.get("categoryName") + ")", req.getRemoteAddr());
        return R.ok("message", "Product " + p.get("name") + " removed successfully.");
    }

    // ---------------- categories ----------------
    @GetMapping("/api/admin/categories")
    public ResponseEntity<Map<String, Object>> categories() {
        List<Map<String, Object>> products = db.products.find();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> c : db.categories.find()) {
            long count = products.stream().filter(p -> U.same(p.get("categoryId"), c.get("id")) || U.same(p.get("categoryId"), c.get("slug"))).count();
            Map<String, Object> m = new LinkedHashMap<>(c);
            m.put("productCount", count);
            out.add(m);
        }
        out.sort(Comparator.comparingDouble(c -> U.num(c.get("displayOrder"))));
        return R.ok("categories", out);
    }

    @PostMapping("/api/admin/categories")
    public ResponseEntity<Map<String, Object>> createCategory(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (!U.has(b.get("name"))) return R.fail(400, "Category name is required.");
            String name = U.str(b.get("name")).trim();
            String slug = name.toLowerCase().replaceAll("[^a-z0-9]+", "-");
            double order = U.num(b.get("displayOrder"));
            Map<String, Object> c = db.categories.insert(U.map("id", slug, "name", name, "slug", slug, "description", U.str(b.get("description")),
                "image", U.str(b.get("image")), "displayOrder", order != 0 ? U.clean(order) : db.categories.count() + 1, "status", "active"));
            audit.log(me, "CATEGORY_CREATED", (String) c.get("id"), "Created new menu category: " + c.get("name"), req.getRemoteAddr());
            return R.status(201, "message", "Category created successfully.", "category", c);
        } catch (Exception e) {
            return R.fail(500, "Server error creating category.");
        }
    }

    @PutMapping("/api/admin/categories/{id}")
    public ResponseEntity<Map<String, Object>> updateCategory(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            Map<String, Object> existing = category(id);
            if (existing == null) return R.fail(404, "Category not found.");
            Map<String, Object> u = new LinkedHashMap<>();
            if (U.has(b.get("name"))) u.put("name", U.str(b.get("name")).trim());
            if (b.containsKey("description")) u.put("description", U.str(b.get("description")).trim());
            if (b.containsKey("image")) u.put("image", U.str(b.get("image")).trim());
            if (b.containsKey("displayOrder")) u.put("displayOrder", U.clean(U.num(b.get("displayOrder"))));
            if (b.containsKey("status")) u.put("status", b.get("status"));
            Map<String, Object> c = db.categories.findByIdAndUpdate((String) existing.get("id"), u);
            audit.log(me, "CATEGORY_UPDATED", id, "Updated category " + c.get("name"), req.getRemoteAddr());
            return R.ok("message", "Category updated successfully.", "category", c);
        } catch (Exception e) {
            return R.fail(500, "Server error updating category.");
        }
    }

    @DeleteMapping("/api/admin/categories/{id}")
    public ResponseEntity<Map<String, Object>> deleteCategory(@AuthenticationPrincipal AuthUser me, @PathVariable String id, HttpServletRequest req) {
        Map<String, Object> existing = category(id);
        if (existing == null) return R.fail(404, "Category not found.");
        int linked = db.products.find(U.map("categoryId", existing.get("id"))).size();
        if (linked > 0) {
            return R.fail(400, "Cannot delete category \"" + existing.get("name") + "\". It contains " + linked + " active products. Reassign or delete those products first.");
        }
        db.categories.findByIdAndDelete((String) existing.get("id"));
        audit.log(me, "CATEGORY_DELETED", id, "Deleted category: " + existing.get("name"), req.getRemoteAddr());
        return R.ok("message", "Category \"" + existing.get("name") + "\" removed successfully.");
    }

    // ---------------- public menu ----------------
    @GetMapping("/api/public/menu")
    public ResponseEntity<Map<String, Object>> publicMenu() {
        List<Map<String, Object>> cats = db.categories.find(U.map("status", "active"));
        List<Map<String, Object>> products = db.products.find(U.map("isAvailable", true));
        cats.sort(Comparator.comparingDouble(c -> U.num(c.get("displayOrder"))));
        List<Object> menu = new ArrayList<>();
        for (Map<String, Object> cat : cats) {
            List<Object> items = new ArrayList<>();
            for (Map<String, Object> p : products) {
                if (U.same(p.get("categoryId"), cat.get("id")) || U.same(p.get("categoryId"), cat.get("slug"))) items.add(p);
            }
            if (!items.isEmpty()) menu.add(U.map("id", U.has(cat.get("id")) ? cat.get("id") : cat.get("slug"), "name", cat.get("name"),
                "description", cat.get("description"), "items", items));
        }
        return R.ok("categories", menu, "products", products);
    }

    // ---------------- coupons ----------------
    @GetMapping("/api/admin/coupons")
    public ResponseEntity<Map<String, Object>> coupons() {
        List<Map<String, Object>> list = db.coupons.find();
        list.sort(Comparator.comparing((Map<String, Object> c) -> ts(c.get("createdAt"))).reversed());
        return R.ok("count", list.size(), "coupons", list);
    }

    @PostMapping("/api/admin/coupons")
    public ResponseEntity<Map<String, Object>> createCoupon(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            Object discount = b.containsKey("discountValue") ? b.get("discountValue") : b.get("discount");
            if (!U.has(b.get("code")) || discount == null) return R.fail(400, "Coupon code and discount value are required.");
            String code = U.str(b.get("code")).trim().toUpperCase();
            if (db.coupons.findOne(U.map("code", code)) != null) return R.fail(400, "A coupon with this code already exists.");
            double limit = U.num(b.get("usageLimit"));
            Map<String, Object> c = db.coupons.insert(U.map("code", code, "type", "fixed".equals(b.get("type")) ? "fixed" : "percentage",
                "discountValue", U.clean(U.num(discount)), "maxDiscount", U.has(b.get("maxDiscount")) ? U.clean(U.num(b.get("maxDiscount"))) : null,
                "minOrderAmount", U.clean(U.num(b.get("minOrderAmount"))), "validUntil", U.strOr(b.get("validUntil"), "2027-12-31"),
                "usageLimit", limit != 0 ? U.clean(limit) : 100, "usedCount", 0, "status", "active", "description", U.str(b.get("description")).trim()));
            audit.log(me, "COUPON_CREATED", (String) c.get("id"), "Created coupon " + c.get("code") + " (" + c.get("type") + ": " + price(c.get("discountValue")) + ")", req.getRemoteAddr());
            return R.status(201, "message", "Coupon " + c.get("code") + " created successfully.", "coupon", c);
        } catch (Exception e) {
            return R.fail(500, "Server error creating coupon.");
        }
    }

    @PutMapping("/api/admin/coupons/{id}")
    public ResponseEntity<Map<String, Object>> updateCoupon(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (db.coupons.findById(id) == null) return R.fail(404, "Coupon not found.");
            Map<String, Object> u = new LinkedHashMap<>();
            for (String k : List.of("discountValue", "maxDiscount", "minOrderAmount", "usageLimit")) if (b.containsKey(k)) u.put(k, U.clean(U.num(b.get(k))));
            if (b.containsKey("validUntil")) u.put("validUntil", b.get("validUntil"));
            if (b.containsKey("status")) u.put("status", b.get("status"));
            if (b.containsKey("description")) u.put("description", U.str(b.get("description")).trim());
            Map<String, Object> c = db.coupons.findByIdAndUpdate(id, u);
            audit.log(me, "COUPON_UPDATED", id, "Updated coupon " + c.get("code") + " status=" + c.get("status"), req.getRemoteAddr());
            return R.ok("message", "Coupon updated successfully.", "coupon", c);
        } catch (Exception e) {
            return R.fail(500, "Server error updating coupon.");
        }
    }

    @DeleteMapping("/api/admin/coupons/{id}")
    public ResponseEntity<Map<String, Object>> deleteCoupon(@AuthenticationPrincipal AuthUser me, @PathVariable String id, HttpServletRequest req) {
        Map<String, Object> c = db.coupons.findById(id);
        if (c == null) return R.fail(404, "Coupon not found.");
        db.coupons.findByIdAndDelete(id);
        audit.log(me, "COUPON_DELETED", id, "Deleted coupon: " + c.get("code"), req.getRemoteAddr());
        return R.ok("message", "Coupon " + c.get("code") + " removed.");
    }

    @PostMapping("/api/public/coupons/validate")
    public ResponseEntity<Map<String, Object>> validateCoupon(@RequestBody(required = false) Map<String, Object> b) {
        try {
            b = U.body(b);
            Object orderTotal = b.containsKey("orderTotal") ? b.get("orderTotal") : b.get("orderAmount");
            if (!U.has(b.get("code"))) return R.fail(400, "Coupon code required.");
            String code = U.str(b.get("code")).trim().toUpperCase();
            Map<String, Object> c = db.coupons.findOne(U.map("code", code, "status", "active"));
            if (c == null) return R.fail(404, "Invalid or expired coupon code.");
            if (U.has(c.get("validUntil"))) {
                try {
                    LocalDate until = LocalDate.parse(U.str(c.get("validUntil")).substring(0, 10));
                    if (until.atStartOfDay().toInstant(ZoneOffset.UTC).isBefore(Instant.now())) return R.fail(400, "This coupon has expired.");
                } catch (Exception ignored) { /* unparsable date: treated as not expired */ }
            }
            if (U.has(c.get("usageLimit")) && U.num(c.get("usedCount")) >= U.num(c.get("usageLimit"))) return R.fail(400, "Coupon usage limit has been reached.");
            double total = U.num(orderTotal);
            if (total < U.num(c.get("minOrderAmount"))) return R.fail(400, "Minimum order amount for this coupon is \u20B9" + price(c.get("minOrderAmount")) + ".");
            double discount;
            if ("percentage".equals(c.get("type"))) {
                discount = total * U.num(c.get("discountValue")) / 100;
                if (U.has(c.get("maxDiscount")) && discount > U.num(c.get("maxDiscount"))) discount = U.num(c.get("maxDiscount"));
            } else {
                discount = U.num(c.get("discountValue"));
            }
            discount = Math.min(total, Math.round(discount));
            return R.ok("code", c.get("code"), "discount", U.clean(discount), "finalTotal", U.clean(Math.max(0, total - discount)), "description", c.get("description"));
        } catch (Exception e) {
            return R.fail(500, "Error validating coupon.");
        }
    }
}
