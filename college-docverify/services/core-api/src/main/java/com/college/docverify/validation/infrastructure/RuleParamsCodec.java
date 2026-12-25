package com.college.docverify.validation.infrastructure;

import java.util.LinkedHashMap;
import java.util.Map;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Rule params are stored as JSON text in the database. */
final class RuleParamsCodec {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private RuleParamsCodec() {
    }

    static String write(Map<String, Object> params) {
        return MAPPER.writeValueAsString(params == null ? Map.of() : params);
    }

    static Map<String, Object> read(String json) {
        if (json == null || json.isBlank()) {
            return new LinkedHashMap<>();
        }
        Map<String, Object> parsed = MAPPER.readValue(json, MAP_TYPE);
        return parsed == null ? new LinkedHashMap<>() : parsed;
    }
}
