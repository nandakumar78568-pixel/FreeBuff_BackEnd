package com.college.docverify.findings.application;

import java.util.List;
import java.util.UUID;

/** Where a finding comes from: a document field on a page, or the application form (documentId null). */
public record FindingEvidence(UUID documentId, String field, String value, Integer page, List<Integer> box,
        Double confidence) {
}
