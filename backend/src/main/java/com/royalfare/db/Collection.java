package com.royalfare.db;

import com.royalfare.util.U;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Document-style access to one table (find / findOne / insert / update / delete / count) on top of a Spring Data
 * repository. Mirrors the collection helper of the original JSON store so the business logic ports 1:1.
 * Returned maps are detached copies; changes only persist through insert/update calls.
 */
public class Collection {
    private final JpaRepository<DocEntity, String> repo;
    private final Supplier<DocEntity> factory;

    @SuppressWarnings({"unchecked", "rawtypes"})
    public Collection(JpaRepository repo, Supplier<? extends DocEntity> factory) {
        this.repo = repo;
        this.factory = (Supplier<DocEntity>) factory;
    }

    private static Map<String, Object> toMap(DocEntity e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.id);
        m.put("createdAt", e.createdAt);
        m.put("updatedAt", e.updatedAt);
        if (e.data != null) m.putAll(e.data);
        return m;
    }

    private static boolean matches(Map<String, Object> item, Map<String, Object> filter) {
        if (filter == null) return true;
        for (Map.Entry<String, Object> f : filter.entrySet()) {
            if (f.getValue() == null) continue; // JS: undefined filter values are ignored
            if (!U.same(item.get(f.getKey()), f.getValue())) return false;
        }
        return true;
    }

    private void write(DocEntity e, Map<String, Object> doc) {
        Map<String, Object> data = new LinkedHashMap<>(doc);
        e.id = U.str(data.remove("id"));
        Object c = data.remove("createdAt");
        Object u = data.remove("updatedAt");
        e.createdAt = c == null ? null : String.valueOf(c);
        e.updatedAt = u == null ? null : String.valueOf(u);
        e.data = data;
        repo.save(e);
    }

    public List<Map<String, Object>> find() { return find(null); }

    public List<Map<String, Object>> find(Map<String, Object> filter) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (DocEntity e : repo.findAll()) {
            Map<String, Object> m = toMap(e);
            if (matches(m, filter)) out.add(m);
        }
        return out;
    }

    public Map<String, Object> findOne(Map<String, Object> filter) {
        for (DocEntity e : repo.findAll()) {
            Map<String, Object> m = toMap(e);
            if (matches(m, filter)) return m;
        }
        return null;
    }

    public Map<String, Object> findById(String id) {
        if (id == null) return null;
        return repo.findById(id).map(Collection::toMap).orElse(null);
    }

    public Map<String, Object> insert(Map<String, Object> doc) {
        Map<String, Object> m = new LinkedHashMap<>();
        Object given = doc.get("id");
        m.put("id", U.has(given) ? String.valueOf(given) : U.newId());
        m.put("createdAt", U.has(doc.get("createdAt")) ? doc.get("createdAt") : U.now());
        m.put("updatedAt", U.now());
        m.putAll(doc);
        write(factory.get(), m);
        return m;
    }

    /** Merge `update` into every matching document; returns the last updated document (or null). */
    public Map<String, Object> update(Map<String, Object> filter, Map<String, Object> update) {
        Map<String, Object> last = null;
        for (DocEntity e : repo.findAll()) {
            Map<String, Object> m = toMap(e);
            if (!matches(m, filter)) continue;
            m.putAll(update);
            m.put("updatedAt", U.now());
            write(e, m);
            last = m;
        }
        return last;
    }

    public Map<String, Object> findByIdAndUpdate(String id, Map<String, Object> update) {
        if (id == null) return null;
        return repo.findById(id).map(e -> {
            Map<String, Object> m = toMap(e);
            m.putAll(update);
            m.put("updatedAt", U.now());
            write(e, m);
            return m;
        }).orElse(null);
    }

    public void delete(Map<String, Object> filter) {
        for (DocEntity e : repo.findAll()) if (matches(toMap(e), filter)) repo.delete(e);
    }

    public void findByIdAndDelete(String id) {
        if (id != null) repo.findById(id).ifPresent(repo::delete);
    }

    public long count() { return repo.count(); }

    public long count(Map<String, Object> filter) { return find(filter).size(); }
}
