package com.royalfare.db;

import org.springframework.stereotype.Component;

/** All collections of the application (one table each). */
@Component
public class Db {
    public final Collection users, otps, addresses, orders, reservations, products, categories,
        inventory, coupons, reviews, notifications, auditLogs, settings;

    public Db(UserRepo u, OtpRepo o, AddressRepo a, OrderRepo or, ReservationRepo r, ProductRepo p, CategoryRepo c,
              InventoryRepo i, CouponRepo cp, ReviewRepo rv, NotificationRepo n, AuditLogRepo al, SettingRepo s) {
        users = new Collection(u, UserDoc::new);
        otps = new Collection(o, OtpDoc::new);
        addresses = new Collection(a, AddressDoc::new);
        orders = new Collection(or, OrderDoc::new);
        reservations = new Collection(r, ReservationDoc::new);
        products = new Collection(p, ProductDoc::new);
        categories = new Collection(c, CategoryDoc::new);
        inventory = new Collection(i, InventoryDoc::new);
        coupons = new Collection(cp, CouponDoc::new);
        reviews = new Collection(rv, ReviewDoc::new);
        notifications = new Collection(n, NotificationDoc::new);
        auditLogs = new Collection(al, AuditLogDoc::new);
        settings = new Collection(s, SettingDoc::new);
    }
}
