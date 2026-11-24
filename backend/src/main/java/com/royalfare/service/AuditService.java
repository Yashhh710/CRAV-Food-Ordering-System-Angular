package com.royalfare.service;

import com.royalfare.db.Db;
import com.royalfare.security.AuthUser;
import com.royalfare.util.U;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

/** Writes an entry to the audit log (port of utils/auditLogger.js). */
@Service
public class AuditService {
    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final Db db;

    public AuditService(Db db) { this.db = db; }

    public void log(AuthUser actor, String action, String recordId, String details, String ip) {
        try {
            String name = "System";
            if (actor != null) {
                name = ((U.str(actor.firstName()) + " " + U.str(actor.lastName())).trim());
                if (name.isEmpty()) name = U.str(actor.email());
            }
            String role = actor == null || actor.role() == null ? "SYSTEM" : actor.role().toUpperCase();
            String email = actor == null || actor.email() == null ? "system@crav.example" : actor.email();
            db.auditLogs.insert(U.map(
                "actor", U.map("id", actor == null ? "system" : actor.id(), "name", name, "email", email, "role", role),
                "actorEmail", email, "actorRole", role, "action", action, "recordId", recordId, "details", details,
                "ip", ip == null ? "127.0.0.1" : ip, "timestamp", U.now()));
        } catch (Exception e) {
            log.error("Audit log failed", e);
        }
    }
}
