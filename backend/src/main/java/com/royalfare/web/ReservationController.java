package com.royalfare.web;

import com.royalfare.db.Db;
import com.royalfare.security.AuthUser;
import com.royalfare.service.QrService;
import com.royalfare.util.U;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Table reservations (15 tables, auto-allocated per date/time slot) and the QR verification page. */
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {
    private static final int TOTAL_TABLES = 15;
    private final Db db;
    private final QrService qr;
    private final String baseUrlProp;

    public ReservationController(Db db, QrService qr, @Value("${app.base-url:}") String baseUrlProp) {
        this.db = db; this.qr = qr; this.baseUrlProp = baseUrlProp;
    }

    private String allocateTable(String date, String time) {
        Set<Object> booked = new HashSet<>();
        for (Map<String, Object> r : db.reservations.find(U.map("date", date, "time", time, "status", "Confirmed"))) booked.add(r.get("tableNumber"));
        for (int t = 1; t <= TOTAL_TABLES; t++) {
            String id = "T-" + (t < 10 ? "0" + t : String.valueOf(t));
            if (!booked.contains(id)) return id;
        }
        return null;
    }

    private Map<String, Object> find(String id) {
        Map<String, Object> r = db.reservations.findById(id);
        return r != null ? r : db.reservations.findOne(U.map("bookingId", id));
    }

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> create(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (!U.has(b.get("name")) || !U.has(b.get("email")) || !U.has(b.get("guests")) || !U.has(b.get("date")) || !U.has(b.get("time"))) {
                return R.fail(400, "Please fill in all required reservation fields.");
            }
            String date = U.str(b.get("date")).trim(), time = U.str(b.get("time")).trim();
            String table = allocateTable(date, time);
            if (table == null) return R.fail(409, "All tables are fully booked on " + date + " at " + time + ". Please select an alternate time slot.");
            String bookingId = "CRV-RES-" + U.randomInt(100000, 1000000);
            String verifyUrl = PaymentController.baseUrl(baseUrlProp, req) + "/api/reservations/verify/" + bookingId;
            int guests = (int) U.num(b.get("guests"));
            Map<String, Object> reservation = U.map("id", bookingId, "bookingId", bookingId, "userId", me != null ? me.id() : null,
                "guestName", U.str(b.get("name")).trim(), "phone", U.str(b.get("phone")).trim(), "email", U.str(b.get("email")).trim().toLowerCase(),
                "guests", guests == 0 ? 2 : guests, "date", date, "time", time, "tableNumber", table,
                "specialRequests", U.str(b.get("message")).trim(), "status", "Confirmed", "qrCodeDataUrl", qr.generateQrDataUrl(verifyUrl),
                "verifyUrl", verifyUrl, "createdAt", U.now());
            db.reservations.insert(reservation);
            return R.status(201, "message", "Table reservation confirmed successfully!", "reservation", reservation);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error processing table reservation.");
        }
    }

    @GetMapping("/my-reservations")
    public ResponseEntity<Map<String, Object>> mine(@AuthenticationPrincipal AuthUser me) {
        List<Map<String, Object>> list = db.reservations.find(U.map("userId", me.id()));
        list.sort(Comparator.comparing((Map<String, Object> r) -> Instant.parse(U.str(r.get("createdAt")))).reversed());
        return R.ok("reservations", list);
    }

    @GetMapping("/ticket/{id}")
    public ResponseEntity<Map<String, Object>> ticket(@PathVariable String id) {
        Map<String, Object> r = find(id);
        if (r == null) return R.fail(404, "Reservation ticket not found.");
        return R.ok("reservation", r);
    }

    private static String h(Object v) {
        return U.str(v).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    @GetMapping(value = "/verify/{id}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> verify(@PathVariable String id) {
        Map<String, Object> r = find(id);
        if (r == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).contentType(MediaType.TEXT_HTML).body("""
                <div style="font-family: Arial, sans-serif; text-align: center; padding: 50px;">
                  <h2 style="color: #D90019;">\u274C Invalid Ticket</h2>
                  <p>This reservation does not exist in the CRAV system.</p>
                </div>""");
        }
        String html = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="UTF-8">
              <title>Reservation Verified - CRAV</title>
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <style>
                body { font-family: 'Poppins', Arial, sans-serif; background: #080808; color: #FFF9E9; display: flex; align-items: center; justify-content: center; min-height: 100vh; margin: 0; padding: 20px; }
                .card { background: #181818; border: 1px solid #333; border-top: 4px solid #D90019; border-radius: 16px; padding: 32px; max-width: 420px; width: 100%%; text-align: center; box-shadow: 0 10px 30px rgba(0,0,0,0.5); }
                .badge { background: #22c55e22; color: #22c55e; border: 1px solid #22c55e; padding: 6px 14px; border-radius: 20px; font-weight: bold; font-size: 13px; display: inline-block; margin-bottom: 20px; }
                .row { display: flex; justify-content: space-between; margin-bottom: 12px; font-size: 14px; border-bottom: 1px dashed #2a2a2a; padding-bottom: 8px; }
                .label { color: #888; }
                .val { font-weight: 600; color: #FFF9E9; }
                .table-box { background: #D90019; color: #fff; font-size: 24px; font-weight: bold; padding: 12px; border-radius: 8px; margin: 20px 0; }
              </style>
            </head>
            <body>
              <div class="card">
                <h2 style="color: #D90019; margin: 0 0 8px 0; letter-spacing: 2px;">CRAV</h2>
                <p style="color: #F5B900; margin: 0 0 20px 0; font-size: 13px;">Official Digital Reservation</p>
                <div class="badge">\u2713 VERIFIED &amp; CONFIRMED</div>
                <div class="table-box">Table %s</div>
                <div class="row"><span class="label">Booking ID</span><span class="val">%s</span></div>
                <div class="row"><span class="label">Guest Name</span><span class="val">%s</span></div>
                <div class="row"><span class="label">Guests</span><span class="val">%s Persons</span></div>
                <div class="row"><span class="label">Date</span><span class="val">%s</span></div>
                <div class="row"><span class="label">Time</span><span class="val">%s</span></div>
                <div class="row"><span class="label">Contact</span><span class="val">%s</span></div>
                <p style="color: #666; font-size: 12px; margin-top: 24px;">Please present this verification to the reception upon arrival.</p>
              </div>
            </body>
            </html>
            """.formatted(h(r.get("tableNumber")), h(r.get("bookingId")), h(r.get("guestName")), h(r.get("guests")), h(r.get("date")), h(r.get("time")), h(r.get("phone")));
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(html);
    }
}
