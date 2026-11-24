package com.royalfare.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.royalfare.db.Db;
import com.royalfare.security.Roles;
import com.royalfare.util.U;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Bootstrap data on first start: Super Admin, settings, menu, inventory, coupons. */
@Component
public class Seeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(Seeder.class);
    private final Db db;
    private final PasswordEncoder encoder;
    private final String adminEmail, adminPassword;

    public Seeder(Db db, PasswordEncoder encoder,
                  @Value("${app.admin.email:}") String adminEmail,
                  @Value("${app.admin.password:}") String adminPassword) {
        this.db = db;
        this.encoder = encoder;
        this.adminEmail = adminEmail != null ? adminEmail.trim() : "";
        this.adminPassword = adminPassword != null ? adminPassword.trim() : "";
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            seed();
        } catch (Exception e) {
            log.error("Error during database seeding", e);
        }
    }

    private void seed() throws Exception {
        // 1. Super Admin Bootstrap
        // Checks if any SUPER_ADMIN already exists in the database
        Map<String, Object> existingSuperAdmin = db.users.findOne(U.map("role", Roles.SUPER_ADMIN));
        if (existingSuperAdmin == null) {
            if (!adminEmail.isBlank() && !adminPassword.isBlank()) {
                String cleanEmail = adminEmail.toLowerCase();
                Map<String, Object> existingUser = db.users.findOne(U.map("email", cleanEmail));
                if (existingUser != null) {
                    // Elevate without wiping or overwriting their existing custom password if they already set one
                    db.users.findByIdAndUpdate((String) existingUser.get("id"), U.map(
                        "role", Roles.SUPER_ADMIN,
                        "permissions", List.of("*"),
                        "status", "active",
                        "isVerified", true
                    ));
                    log.info("Existing user [{}] elevated to initial Super Admin.", cleanEmail);
                } else {
                    db.users.insert(U.map(
                        "firstName", "Super",
                        "lastName", "Admin",
                        "email", cleanEmail,
                        "phone", "+91 90000 00000",
                        "password", encoder.encode(adminPassword),
                        "role", Roles.SUPER_ADMIN,
                        "permissions", List.of("*"),
                        "status", "active",
                        "isVerified", true,
                        "lastLogin", null
                    ));
                    log.info("Initial Super Admin account bootstrapped for: {}", cleanEmail);
                }
            } else {
                log.warn("No Super Admin found in database, but ADMIN_EMAIL or ADMIN_PASSWORD was not provided. Super Admin initialization skipped.");
            }
        } else {
            log.info("Super Admin account already exists (ID: {}). Existing credentials preserved.", existingSuperAdmin.get("id"));
        }

        // 2. Default settings
        if (db.settings.findOne(U.map("key", "general")) == null) {
            db.settings.insert(U.map("key", "general", "restaurantName", "CRAV", "tagline", "From Craving to Doorstep.",
                "openingHours", "Every Day 11:00 AM to 11:00 PM", "phone", "+91 90000 00000", "email", "hello@crav.example",
                "address", "Online Demonstration Platform (College Software Project)", "currency", "\u20B9",
                "deliveryFee", 40, "taxPercent", 5, "minOrderAmount", 99,
                "announcement", "Welcome to CRAV! Enjoy fresh, hot food delivered to your doorstep."));
        }

        // 3. Products and categories from the bundled menu
        if (db.products.count() == 0) {
            try (InputStream in = new ClassPathResource("seed/crav_menu.json").getInputStream()) {
                JsonNode menu = new ObjectMapper().readTree(in);
                JsonNode cats = menu.get("categories");
                if (cats != null && cats.isArray()) {
                    int order = 1;
                    Pattern meat = Pattern.compile("chicken|pepperoni|meat|beef|fish|prawn", Pattern.CASE_INSENSITIVE);
                    for (JsonNode cat : cats) {
                        String name = cat.get("name").asText();
                        String catId = cat.hasNonNull("id") ? cat.get("id").asText() : name.toLowerCase().replaceAll("\\s+", "-");
                        db.categories.insert(U.map("id", catId, "name", name, "slug", catId, "displayOrder", order++,
                            "status", "active", "description", "Delicious " + name + " selection made fresh."));
                        JsonNode items = cat.get("items");
                        if (items != null && items.isArray()) {
                            for (JsonNode it : items) {
                                String itName = it.get("name").asText();
                                double price = it.hasNonNull("price") ? it.get("price").asDouble(0) : 0;
                                db.products.insert(U.map(
                                    "id", it.hasNonNull("id") ? it.get("id").asText() : "prod_" + U.randomSuffix(8),
                                    "name", itName, "categoryId", catId, "categoryName", name,
                                    "price", price == 0 ? 199 : U.clean(price),
                                    "description", itName + " - freshly prepared with premium ingredients and authentic seasonings.",
                                    "image", it.hasNonNull("image") ? it.get("image").asText() : "assets/models/menu/bbq-chicken-pizza.png",
                                    "isVeg", !meat.matcher(itName).find(), "stockQuantity", 50, "isAvailable", true,
                                    "isFeatured", Math.random() > 0.6, "isPopular", Math.random() > 0.5));
                            }
                        }
                    }
                    log.info("Menu synchronized: {} categories and {} products populated.", db.categories.count(), db.products.count());
                }
            }
        }

        // 4. Sample inventory
        if (db.inventory.count() == 0) {
            String[][] rows = {
                {"Pizza Dough Base (Regular)", "Ingredients", "150", "pcs", "30", "CRAV Bakery Supplies"},
                {"Mozzarella Cheese Blend", "Dairy", "45", "kg", "10", "Metro Dairy Farm"},
                {"Fresh Paneer Cubes", "Dairy", "25", "kg", "5", "Fresh Dairy Co"},
                {"Boneless Chicken Breast", "Meat", "40", "kg", "12", "Royal Poultry"},
                {"CRAV Signature Pizza Sauce", "Sauces", "60", "litres", "15", "In-House Prep"},
                {"Burger Buns (Brioche)", "Bakery", "120", "pcs", "25", "CRAV Bakery Supplies"},
                {"Food Grade Tamper-Proof Boxes", "Packaging", "300", "pcs", "50", "EcoPack India"}};
            for (String[] r : rows) {
                db.inventory.insert(U.map("name", r[0], "category", r[1], "quantity", Integer.parseInt(r[2]), "unit", r[3],
                    "minThreshold", Integer.parseInt(r[4]), "supplier", r[5]));
            }
        }

        // 5. Default coupons
        if (db.coupons.count() == 0) {
            db.coupons.insert(U.map("code", "WELCOME50", "type", "percentage", "discountValue", 20, "maxDiscount", 100,
                "minOrderAmount", 299, "validUntil", "2027-12-31", "usageLimit", 500, "usedCount", 14, "status", "active",
                "description", "Get 20% off up to \u20B9100 on orders above \u20B9299."));
            db.coupons.insert(U.map("code", "CRAVFLAT100", "type", "fixed", "discountValue", 100, "maxDiscount", 100,
                "minOrderAmount", 499, "validUntil", "2027-12-31", "usageLimit", 300, "usedCount", 28, "status", "active",
                "description", "Flat \u20B9100 off on gourmet feasts above \u20B9499."));
        }
    }
}
