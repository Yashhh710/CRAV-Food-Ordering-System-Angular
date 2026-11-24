package com.royalfare.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Delivery partners bundled with the project (deliveryboy.json), assigned deterministically per order id. */
@Component
public class DeliveryBoyCatalog {
    private static final Logger log = LoggerFactory.getLogger(DeliveryBoyCatalog.class);
    private final List<Map<String, Object>> boys = new ArrayList<>();

    @SuppressWarnings("unchecked")
    public DeliveryBoyCatalog() {
        try (InputStream in = new ClassPathResource("seed/deliveryboy.json").getInputStream()) {
            ObjectMapper om = new ObjectMapper();
            JsonNode root = om.readTree(in);
            JsonNode list = root.get("deliveryBoys");
            if (list != null && list.isArray()) for (JsonNode n : list) boys.add(om.convertValue(n, Map.class));
        } catch (Exception e) {
            log.warn("Could not load deliveryboy.json: {}", e.getMessage());
        }
    }

    public Map<String, Object> forOrder(String orderId) {
        if (boys.isEmpty()) return null;
        int hash = 0;
        String s = orderId == null || orderId.isEmpty() ? "CRAV" : orderId;
        for (int i = 0; i < s.length(); i++) { hash = ((hash << 5) - hash) + s.charAt(i); }
        return boys.get((int) (Math.abs((long) hash) % boys.size()));
    }
}
