package com.royalfare.db;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Base of every table. The original app stored schemaless documents; each collection maps to one table with the
 * identity/audit columns plus the document body as JSON text, which keeps all API payloads exactly as before.
 */
@MappedSuperclass
public abstract class DocEntity {
    @Id
    @Column(length = 64)
    public String id;

    @Column(name = "created_at", length = 40)
    public String createdAt;

    @Column(name = "updated_at", length = 40)
    public String updatedAt;

    @Convert(converter = JsonMapConverter.class)
    @Column(name = "data", columnDefinition = "TEXT")
    public Map<String, Object> data = new LinkedHashMap<>();
}
