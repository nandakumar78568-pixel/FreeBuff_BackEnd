package com.college.docverify.validation.domain;

import java.util.List;
import java.util.UUID;

public record RuleEvidence(UUID documentId, String field, String value, Integer page, List<Integer> box,
        Double confidence) {
}
