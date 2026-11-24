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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Staff accounts: list, create, update, delete, password reset and access-request approval. */
@RestController
@RequestMapping("/api/admin/staff")
public class AdminStaffController {
    private final Db db;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    public AdminStaffController(Db db, PasswordEncoder encoder, AuditService audit) { this.db = db; this.encoder = encoder; this.audit = audit; }

    private static boolean validRole(String r) { return Roles.ROLE_PERMISSIONS.containsKey(r) && !r.equals(Roles.CUSTOMER); }
    private static String nice(String role) { return role.replace('_', ' '); }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list() {
        List<Object> staff = new ArrayList<>();
        for (Map<String, Object> u : db.users.find()) {
            String raw = U.str(u.get("role"));
            if (raw.isEmpty() || raw.equalsIgnoreCase("CUSTOMER")) continue;
            String role = raw.toUpperCase();
            Object perms = u.get("permissions") != null ? u.get("permissions") : Roles.ROLE_PERMISSIONS.getOrDefault(role, List.of());
            staff.add(U.map("id", u.get("id"), "firstName", u.get("firstName"), "lastName", u.get("lastName"), "email", u.get("email"),
                "phone", U.str(u.get("phone")), "role", role, "permissions", perms, "status", U.strOr(u.get("status"), "active"),
                "lastLogin", u.get("lastLogin"), "createdAt", u.get("createdAt")));
        }
        return R.ok("staff", staff);
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@AuthenticationPrincipal AuthUser me, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            if (!U.has(b.get("firstName")) || !U.has(b.get("lastName")) || !U.has(b.get("email")) || !U.has(b.get("password")) || !U.has(b.get("role"))) {
                return R.fail(400, "First name, last name, email, password and role are required.");
            }
            String email = U.str(b.get("email")).trim().toLowerCase(), target = U.str(b.get("role")).trim().toUpperCase();
            if (!validRole(target)) return R.fail(400, "Invalid staff role specified.");
            if (!Roles.SUPER_ADMIN.equals(me.role())) return R.fail(403, "Only an authorized Super Admin can create privileged staff accounts and assign roles.");
            if (db.users.findOne(U.map("email", email)) != null) return R.fail(400, "An account with this email already exists.");
            List<Object> given = U.asList(b.get("permissions"));
            Object perms = !given.isEmpty() ? given : Roles.ROLE_PERMISSIONS.getOrDefault(target, List.of());
            Map<String, Object> s = db.users.insert(U.map("firstName", U.str(b.get("firstName")).trim(), "lastName", U.str(b.get("lastName")).trim(),
                "email", email, "phone", U.str(b.get("phone")).trim(), "password", encoder.encode(U.str(b.get("password"))), "role", target,
                "permissions", perms, "status", "active", "isVerified", true, "createdBy", me.id(), "lastLogin", null));
            audit.log(me, "STAFF_CREATED", (String) s.get("id"), "Created new staff account: " + email + " (" + target + ")", req.getRemoteAddr());
            return R.status(201, "message", "Staff account created successfully for " + b.get("firstName") + " " + b.get("lastName") + ".",
                "staff", U.map("id", s.get("id"), "firstName", s.get("firstName"), "lastName", s.get("lastName"), "email", s.get("email"),
                    "phone", s.get("phone"), "role", s.get("role"), "permissions", s.get("permissions"), "status", s.get("status"), "createdAt", s.get("createdAt")));
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error creating staff account.");
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            Map<String, Object> target = db.users.findById(id);
            if (target == null) return R.fail(404, "Staff user not found.");
            String curRole = U.str(target.get("role")).toUpperCase();
            Object role = b.get("role"), status = b.get("status");
            if (target.get("id").equals(me.id())) {
                if ((U.has(role) && !U.str(role).equalsIgnoreCase(curRole)) || (U.has(status) && !U.str(status).equals(U.str(target.get("status"))))) {
                    return R.fail(403, "Security restriction: You cannot modify your own role or account status.");
                }
            }
            String targetRole = U.str(target.get("role"));
            if (U.has(role)) {
                String formatted = U.str(role).trim().toUpperCase();
                if (!validRole(formatted)) return R.fail(400, "Invalid staff role specified.");
                if (curRole.equals(Roles.SUPER_ADMIN) && !formatted.equals(Roles.SUPER_ADMIN)
                    && db.users.find(U.map("role", Roles.SUPER_ADMIN, "status", "active")).size() <= 1) {
                    return R.fail(403, "Action blocked: Cannot demote the only remaining active Super Admin.");
                }
                if (formatted.equals(Roles.SUPER_ADMIN) && !Roles.SUPER_ADMIN.equals(me.role())) return R.fail(403, "Only a Super Admin can assign the Super Admin role.");
                targetRole = formatted;
            }
            if (U.has(status) && !"active".equals(status) && curRole.equals(Roles.SUPER_ADMIN)
                && db.users.find(U.map("role", Roles.SUPER_ADMIN, "status", "active")).size() <= 1) {
                return R.fail(403, "Action blocked: Cannot deactivate the only remaining active Super Admin.");
            }
            Map<String, Object> u = new LinkedHashMap<>();
            if (U.has(b.get("firstName"))) u.put("firstName", U.str(b.get("firstName")).trim());
            if (U.has(b.get("lastName"))) u.put("lastName", U.str(b.get("lastName")).trim());
            if (b.containsKey("phone")) u.put("phone", U.str(b.get("phone")).trim());
            if (U.has(targetRole)) u.put("role", targetRole);
            if (U.has(status)) u.put("status", status);
            if (b.get("permissions") instanceof List) u.put("permissions", b.get("permissions"));
            Map<String, Object> up = db.users.findByIdAndUpdate(id, u);
            audit.log(me, "STAFF_UPDATED", id, "Updated staff " + up.get("email") + ": Role=" + up.get("role") + ", Status=" + up.get("status"), req.getRemoteAddr());
            return R.ok("message", "Staff account updated successfully.", "staff", U.map("id", up.get("id"), "firstName", up.get("firstName"),
                "lastName", up.get("lastName"), "email", up.get("email"), "phone", up.get("phone"), "role", up.get("role"),
                "permissions", up.get("permissions"), "status", up.get("status"), "updatedAt", up.get("updatedAt")));
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail(500, "Server error updating staff account.");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@AuthenticationPrincipal AuthUser me, @PathVariable String id, HttpServletRequest req) {
        Map<String, Object> t = db.users.findById(id);
        if (t == null) return R.fail(404, "Staff member not found.");
        if (t.get("id").equals(me.id())) return R.fail(403, "Security restriction: You cannot delete your own account.");
        if (U.str(t.get("role")).equalsIgnoreCase(Roles.SUPER_ADMIN) && db.users.find(U.map("role", Roles.SUPER_ADMIN)).size() <= 1) {
            return R.fail(403, "Action blocked: Cannot delete the only remaining Super Admin.");
        }
        db.users.findByIdAndDelete(id);
        audit.log(me, "STAFF_DELETED", id, "Deleted staff account: " + t.get("email") + " (" + t.get("role") + ")", req.getRemoteAddr());
        return R.ok("message", "Staff account for " + t.get("email") + " was permanently removed.");
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        b = U.body(b);
        String np = U.str(b.get("newPassword"));
        if (np.length() < 6) return R.fail(400, "New password must be at least 6 characters long.");
        Map<String, Object> t = db.users.findById(id);
        if (t == null) return R.fail(404, "Staff member not found.");
        db.users.findByIdAndUpdate(id, U.map("password", encoder.encode(np)));
        audit.log(me, "STAFF_PASSWORD_RESET", id, "Administrative password reset performed for " + t.get("email"), req.getRemoteAddr());
        return R.ok("message", "Password reset successfully for " + t.get("email") + ".");
    }

    @GetMapping("/requests")
    public ResponseEntity<Map<String, Object>> requests() {
        List<Object> out = new ArrayList<>();
        for (Map<String, Object> u : db.users.find()) {
            if (!"pending_approval".equals(u.get("status"))) continue;
            String name = (U.str(u.get("firstName")) + " " + U.str(u.get("lastName"))).trim();
            out.add(U.map("id", u.get("id"), "firstName", u.get("firstName"), "lastName", u.get("lastName"), "name", name.isEmpty() ? u.get("email") : name,
                "email", u.get("email"), "phone", U.str(u.get("phone")), "requestedRole", U.strOr(u.get("requestedRole"), U.strOr(u.get("role"), "STAFF")).toUpperCase(),
                "notes", U.str(u.get("requestNotes")), "requestedAt", U.has(u.get("requestedAt")) ? u.get("requestedAt") : u.get("createdAt")));
        }
        return R.ok("count", out.size(), "requests", out);
    }

    @PostMapping("/requests/{id}/approve")
    public ResponseEntity<Map<String, Object>> approve(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        try {
            b = U.body(b);
            Map<String, Object> a = db.users.findById(id);
            if (a == null) return R.fail(404, "Staff request not found.");
            String finalRole = U.strOr(b.get("assignedRole"), U.strOr(a.get("requestedRole"), U.strOr(a.get("role"), "KITCHEN_STAFF"))).toUpperCase();
            if (!validRole(finalRole)) return R.fail(400, "Invalid staff role specified.");
            Map<String, Object> up = db.users.findByIdAndUpdate(id, U.map("role", finalRole, "status", "active",
                "permissions", Roles.ROLE_PERMISSIONS.getOrDefault(finalRole, List.of()), "approvedBy", U.str(me.firstName()) + " " + U.str(me.lastName()), "approvedAt", U.now()));
            audit.log(me, "STAFF_REQUEST_APPROVED", id, "Admin approved staff request for " + a.get("email") + " as " + finalRole, req.getRemoteAddr());
            return R.ok("message", "Staff request approved! " + U.strOr(a.get("firstName"), U.str(a.get("email"))) + " is now an active " + nice(finalRole) + ".",
                "user", U.map("id", up.get("id"), "email", up.get("email"), "role", up.get("role"), "status", up.get("status")));
        } catch (Exception e) {
            return R.fail(500, "Server error approving staff request.");
        }
    }

    @PostMapping("/requests/{id}/reject")
    public ResponseEntity<Map<String, Object>> reject(@AuthenticationPrincipal AuthUser me, @PathVariable String id, @RequestBody(required = false) Map<String, Object> b, HttpServletRequest req) {
        b = U.body(b);
        Map<String, Object> a = db.users.findById(id);
        if (a == null) return R.fail(404, "Staff request not found.");
        db.users.findByIdAndUpdate(id, U.map("status", "rejected", "role", "CUSTOMER", "rejectedBy", U.str(me.firstName()) + " " + U.str(me.lastName()),
            "rejectionReason", U.strOr(b.get("reason"), "Application rejected by management"), "rejectedAt", U.now()));
        audit.log(me, "STAFF_REQUEST_REJECTED", id, "Staff request for " + a.get("email") + " was rejected. Reason: " + U.strOr(b.get("reason"), "N/A"), req.getRemoteAddr());
        return R.ok("message", "Access request for " + a.get("email") + " was rejected.");
    }
}
