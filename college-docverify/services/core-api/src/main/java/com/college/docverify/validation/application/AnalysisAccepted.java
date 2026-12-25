package com.college.docverify.validation.application;

import java.util.UUID;

public record AnalysisAccepted(UUID documentId, int fieldsStored, UUID validationRunId) {
}
