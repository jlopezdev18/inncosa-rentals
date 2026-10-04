package com.inncosa.rentals.audit.service;

import java.util.*;

// Free text is used only to detect changes in memory; it never enters persisted values.
public final class AuditSnapshot {
    private final Map<String, Object> values = new LinkedHashMap<>();
    private final Map<String, Object> comparisons = new LinkedHashMap<>();

    public AuditSnapshot safe(String field, Object value) {
        values.put(field, value);
        comparisons.put(field, value);
        return this;
    }
    public AuditSnapshot text(String field, String value) {
        comparisons.put(field, value);
        return this;
    }
    public Set<String> changesFrom(AuditSnapshot previous) {
        Set<String> fields = new TreeSet<>(comparisons.keySet());
        fields.addAll(previous.comparisons.keySet());
        fields.removeIf(field -> previous.comparisons.containsKey(field) == comparisons.containsKey(field)
                && Objects.equals(previous.comparisons.get(field), comparisons.get(field)));
        return fields;
    }
    public Map<String, Object> changedValues(Set<String> fields) {
        Map<String, Object> result = new LinkedHashMap<>();
        fields.forEach(field -> { if (values.containsKey(field)) result.put(field, values.get(field)); });
        return result;
    }
}
