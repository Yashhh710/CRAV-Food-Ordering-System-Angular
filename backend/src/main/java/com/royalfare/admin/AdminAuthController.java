package com.royalfare.admin;

import com.royalfare.db.Db;
import com.royalfare.security.AuthUser;
import com.royalfare.security.JwtService;
import com.royalfare.security.Roles;
import com.royalfare.service.AuditService;
import com.royalfare.util.U;
import com.royalfare.web.R;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Staff sign-in, profile and access requests. */
@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {
    private final Db db;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final AuditService audit;

    public AdminAuthController(Db db, PasswordEncoder encoder, JwtService jwt, AuditService audit) {
        this.db = db; this.encoder = encoder; this.jwt = jwt; this.audit = audit;
    }

    static List<Object> effectivePermissions(Map<String, Object> user, String role) {
        List<Object> own = U.asList(user.get("permissions"));
        if (!own.isEmpty()) return own;
        return new java.util.ArrayList<>(Roles.ROLE_PERMISSIONS.getOrDefault(role, List.of()));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (!U.has(b.get("email")) || !U.has(b.get("password"))) return R.fail(400, "Email and password are required.");
            Map<String, Object> user = db.users.findOne(U.map("email", U.str(b.get("email")).trim().toLowerCase()));
            if (user == null) return R.fail(401, "Invalid administrative credentials.");
            String role = U.str(user.get("role")).toUpperCase();
            if (role.isEmpty() || role.equals(Roles.CUSTOMER)) return R.fail(403, "Access denied. You do not have staff or administrator privileges.");
            String status = U.str(user.get("status"));
            if (status.equals("pending_approval") || status.equals("pending")) {
                String requested = U.strOr(user.get("requestedRole"), U.strOr(user.get("role"), "Staff")).replace('_', ' ');
                return R.fail(403, "Your staff access request for \"" + requested + "\" is currently pending approval by the Admin. Once approved, your station will be unlocked.", "isPending", true);
            }
            if (status.equals("inactive") || status.equals("suspended")) return R.fail(403, "This staff account has been deactivated. Please contact the Super Admin.");
            String stored = (String) user.get("password");
            boolean match = stored != null && (stored.startsWith("$2") ? encoder.matches(U.str(b.get("password")), stored) : stored.equals(U.str(b.get("password"))));
            if (!match) return R.fail(401, "Invalid administrative credentials.");
            String id = (String) user.get("id");
            db.users.findByIdAndUpdate(id, U.map("lastLogin", U.now()));
            String token = jwt.sign(id, (String) user.get("email"), false);
            AuthUser actor = new AuthUser(id, (String) user.get("email"), (String) user.get("firstName"), (String) user.get("lastName"), null, role, List.of(), status, null);
            audit.log(actor, "ADMIN_LOGIN", id, "Staff member logged in with role: " + role, req.getRemoteAddr());
            Map<String, Object> fresh = db.users.findById(id);
            return R.ok("message", "Welcome to CRAV Control Center, " + user.get("firstName") + "!", "token", token,
                "user", U.map("id", id, "firstName", user.get("firstName"), "lastName", user.get("lastName"), "email", user.get("email"),
                    "phone", user.get("phone"), "role", role, "permissions", effectivePermissions(user, role),
                    "status", U.strOr(user.get("status"), "active"), "lastLogin", fresh.get("lastLogin")));
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error processing admin authentication.");
        }
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(@AuthenticationPrincipal AuthUser me) {
        Map<String, Object> user = db.users.findById(me.id());
        if (user == null) return R.fail(404, "Staff user not found.");
        String role = U.str(user.get("role")).toUpperCase();
        return R.ok("user", U.map("id", user.get("id"), "firstName", user.get("firstName"), "lastName", user.get("lastName"),
            "email", user.get("email"), "phone", user.get("phone"), "role", role, "permissions", effectivePermissions(user, role),
            "status", U.strOr(user.get("status"), "active"), "lastLogin", user.get("lastLogin"), "createdAt", user.get("createdAt")));
    }

    @PostMapping("/request-access")
    public ResponseEntity<Map<String, Object>> requestAccess(@RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (!U.has(b.get("firstName")) || !U.has(b.get("lastName")) || !U.has(b.get("email")) || !U.has(b.get("password")) || !U.has(b.get("requestedRole"))) {
                return R.fail(400, "First name, last name, email, password and desired role are required.");
            }
            String email = U.str(b.get("email")).trim().toLowerCase();
            String roleKey = U.str(b.get("requestedRole")).trim().toUpperCase();
            if (!Roles.ROLE_PERMISSIONS.containsKey(roleKey) || roleKey.equals(Roles.CUSTOMER) || roleKey.equals(Roles.SUPER_ADMIN)) {
                return R.fail(400, "Invalid role selected. Please choose a valid operational staff role.");
            }
            String first = U.str(b.get("firstName")).trim(), last = U.str(b.get("lastName")).trim();
            String done = "Your request to join as \"" + roleKey.replace('_', ' ') + "\" has been submitted! Once approved by the Super Admin, your designated station will be unlocked.";
            Map<String, Object> existing = db.users.findOne(U.map("email", email));
            if (existing != null) {
                String exRole = U.str(existing.get("role"));
                if (!exRole.isEmpty() && !exRole.equalsIgnoreCase("CUSTOMER") && "active".equals(existing.get("status"))) {
                    return R.fail(400, "You already have an active staff account. Please sign in directly.");
                }
                if ("pending_approval".equals(existing.get("status"))) return R.fail(400, "You already have an access request pending approval by the Admin.");
                db.users.findByIdAndUpdate((String) existing.get("id"), U.map("firstName", first, "lastName", last,
                    "phone", U.has(b.get("phone")) ? b.get("phone") : U.str(existing.get("phone")), "role", roleKey, "requestedRole", roleKey,
                    "status", "pending_approval", "requestNotes", U.str(b.get("notes")), "requestedAt", U.now()));
                audit.log(new AuthUser((String) existing.get("id"), email, first, last, null, roleKey, List.of(), null, null),
                    "STAFF_ACCESS_REQUESTED", (String) existing.get("id"), "User applied for staff access as: " + roleKey, req.getRemoteAddr());
                return R.status(201, "message", done);
            }
            Map<String, Object> created = db.users.insert(U.map("firstName", first, "lastName", last, "email", email, "phone", U.str(b.get("phone")).trim(),
                "password", encoder.encode(U.str(b.get("password"))), "role", roleKey, "requestedRole", roleKey, "status", "pending_approval",
                "permissions", Roles.ROLE_PERMISSIONS.getOrDefault(roleKey, List.of()), "isVerified", true, "requestNotes", U.str(b.get("notes")),
                "requestedAt", U.now(), "createdAt", U.now()));
            audit.log(new AuthUser((String) created.get("id"), email, first, last, null, roleKey, List.of(), null, null),
                "STAFF_ACCESS_REQUESTED", (String) created.get("id"), "New staff application received for role: " + roleKey, req.getRemoteAddr());
            return R.status(201, "message", done);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error submitting access request.");
        }
    }
}
