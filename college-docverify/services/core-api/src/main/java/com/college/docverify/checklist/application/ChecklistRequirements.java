package com.college.docverify.checklist.application;

import com.college.docverify.common.model.DocumentType;
import java.util.Set;
import java.util.UUID;

/** What other modules need from a checklist: which version, and which document types are required. */
public record ChecklistRequirements(UUID checklistId, int version, Set<DocumentType> required) {
}