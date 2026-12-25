package com.college.docverify.findings.application;

import com.college.docverify.findings.domain.Finding;

final class FindingViews {

    private FindingViews() {
    }

    static FindingView from(Finding f) {
        return new FindingView(f.getId(), f.getApplicationId(), f.getRunId(), f.getDocumentId(),
                FindingCategory.valueOf(f.getCategory()), FindingSeverity.valueOf(f.getSeverity()),
                f.getStatus().name(), f.isAdvisory(), f.getReason(), EvidenceCodec.read(f.getEvidence()),
                f.getReviewedBy(), f.getReviewedAt(), f.getReviewComment(), f.getCreatedAt());
    }
}
