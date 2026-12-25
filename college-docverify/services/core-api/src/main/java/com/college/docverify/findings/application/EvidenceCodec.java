package com.college.docverify.findings.application;

import java.util.List;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Reads and writes the evidence JSON stored with a finding. */
final class EvidenceCodec {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final TypeReference<List<FindingEvidence>> LIST_TYPE = new TypeReference<>() {
    };

    private EvidenceCodec() {
    }

    static String write(List<FindingEvidence> evidence) {
        return MAPPER.writeValueAsString(evidence == null ? List.of() : evidence);
    }

    static List<FindingEvidence> read(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(json, LIST_TYPE);
        } catch (RuntimeException e) {
            return List.of();
        }
    }
}
