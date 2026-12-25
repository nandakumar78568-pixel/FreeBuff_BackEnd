package com.college.docverify.validation.domain;

import com.college.docverify.common.model.DocumentType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Small helpers to read the admin-managed JSON parameters of a rule. */
final class RuleParams {

    private RuleParams() {
    }

    static String string(Rule rule, String key) {
        Object value = rule.params() == null ? null : rule.params().get(key);
        return value == null ? null : value.toString();
    }

    static DocumentType documentType(Rule rule, String key) {
        String raw = string(rule, key);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return DocumentType.valueOf(raw.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    static List<DocumentType> documentTypes(Rule rule, String key) {
        Object value = rule.params() == null ? null : rule.params().get(key);
        List<DocumentType> types = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object item : list) {
                if (item == null) {
                    continue;
                }
                try {
                    types.add(DocumentType.valueOf(item.toString().trim()));
                } catch (IllegalArgumentException ignored) {
                    // skip unknown document types instead of crashing the whole run
                }
            }
        }
        return types;
    }

    static Map<String, Object> asMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> typed = (Map<String, Object>) map;
            return typed;
        }
        return Map.of();
    }
}
