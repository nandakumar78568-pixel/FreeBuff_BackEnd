package com.college.docverify.checklist.application;

import com.college.docverify.checklist.domain.Checklist;
import com.college.docverify.checklist.domain.ChecklistItem;
import com.college.docverify.checklist.domain.ChecklistRepository;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.model.DocumentType;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ChecklistQueries {

    private final ChecklistRepository checklists;

    public ChecklistQueries(ChecklistRepository checklists) {
        this.checklists = checklists;
    }

    public ChecklistView activeFor(UUID categoryId) {
        return ChecklistView.from(activeChecklist(categoryId));
    }

    public ChecklistView get(UUID id) {
        return ChecklistView.from(checklists.findById(id)
                .orElseThrow(() -> DocVerifyException.notFound("Checklist not found.")));
    }

    /** Used by the admission module when an application is submitted. */
    public ChecklistRequirements requirementsFor(UUID categoryId) {
        Checklist checklist = activeChecklist(categoryId);
        Set<DocumentType> required = checklist.getItems().stream()
                .filter(ChecklistItem::isRequired)
                .map(ChecklistItem::getDocumentType)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(DocumentType.class)));
        return new ChecklistRequirements(checklist.getId(), checklist.getVersionNo(), required);
    }

    private Checklist activeChecklist(UUID categoryId) {
        return checklists.findActiveByCategory(categoryId)
                .orElseThrow(() -> DocVerifyException.businessRule("no-active-checklist", "No checklist",
                        "No active document checklist exists for this admission category."));
    }
}