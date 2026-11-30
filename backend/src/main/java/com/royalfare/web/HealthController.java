
package com.royalfare.web;

import com.royalfare.util.U;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/")
    public Map<String, Object> home() {
        return U.map(
            "status", "online",
            "project", "CRAV",
            "message", "CRAV Backend is Running!",
            "tagline", "From Craving to Doorstep",
            "mode", "Academic / Demo Mode"
        );
    }

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        return U.map(
            "status", "online",
            "platform", "CRAV - From Craving to Doorstep",
            "mode", "Academic / Demo Mode",
            "timestamp", U.now()
        );
    }
}
