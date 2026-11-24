package com.royalfare.util;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Small helpers for working with JSON-like documents (Map / List / String / Number). */
public final class U {
    private U() {}

    /** Insertion-ordered map from key/value pairs: U.map("a", 1, "b", 2). */
    public static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    /** ISO-8601 timestamp with millisecond precision (same shape as JavaScript's toISOString()). */
    public static String now() { return Instant.now().truncatedTo(ChronoUnit.MILLIS).toString(); }

    public static String randomSuffix(int len) {
        String chars = "0123456789abcdefghijklmnopqrstuvwxyz";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) sb.append(chars.charAt(ThreadLocalRandom.current().nextInt(chars.length())));
        return sb.toString();
    }

    public static String newId() { return "crav_" + System.currentTimeMillis() + "_" + randomSuffix(6); }

    public static int randomInt(int minInclusive, int maxExclusive) {
        return ThreadLocalRandom.current().nextInt(minInclusive, maxExclusive);
    }

    public static boolean has(Object v) {
        if (v == null) return false;
        if (v instanceof String s) return !s.isEmpty();
        if (v instanceof Boolean b) return b;
        if (v instanceof Number n) return n.doubleValue() != 0;
        return true;
    }

    public static String str(Object v) { return v == null ? "" : String.valueOf(v); }
    public static String strOr(Object v, String dflt) { return has(v) ? String.valueOf(v) : dflt; }

    public static double num(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(String.valueOf(v).trim()); } catch (NumberFormatException e) { return 0; }
    }

    public static boolean isNum(Object v) {
        if (v instanceof Number) return true;
        if (v == null) return false;
        try { Double.parseDouble(String.valueOf(v).trim()); return !String.valueOf(v).isBlank(); } catch (NumberFormatException e) { return false; }
    }

    public static int intVal(Object v) { return (int) Math.round(num(v)); }
    public static boolean bool(Object v) { return v instanceof Boolean b ? b : "true".equalsIgnoreCase(str(v)); }

    /** Number as JSON would print it: integral values without a decimal part. */
    public static Object clean(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e15) return (long) d;
        return d;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> asMap(Object v) {
        return v instanceof Map ? (Map<String, Object>) v : new LinkedHashMap<>();
    }

    @SuppressWarnings("unchecked")
    public static List<Object> asList(Object v) {
        return v instanceof List ? (List<Object>) v : new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> asMaps(Object v) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (v instanceof List<?> l) for (Object o : l) if (o instanceof Map) out.add((Map<String, Object>) o);
        return out;
    }

    /** Request body helper: tolerate a missing body. */
    public static Map<String, Object> body(Map<String, Object> b) { return b == null ? new LinkedHashMap<>() : b; }

    public static double round2(double d) { return Math.round(d * 100.0) / 100.0; }

    /** JS-like strict equality between two JSON values (numbers compared numerically). */
    public static boolean same(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) return x.doubleValue() == y.doubleValue();
        return java.util.Objects.equals(a, b);
    }
}
