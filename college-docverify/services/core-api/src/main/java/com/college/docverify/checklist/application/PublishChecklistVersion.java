package com.college.docverify.checklist.application;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.checklist.domain.Checklist;
import com.college.docverify.checklist.domain.ChecklistItem;
import com.college.docverify.checklist.domain.ChecklistRepository;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.model.DocumentType;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POST /checklists. Old versions stay as they are, so old applications keep the version they were checked against. */
@Service
public class PublishChecklistVersion {

    public record ItemSpec(DocumentType documentType, boolean required, String description) {
    }

    private final ChecklistRepository checklists;
    private final ApplicationLookup applications;
    private final AuditRecorder audit;
    private final Clock clock;

    public PublishChecklistVersion(ChecklistRepository checklists, ApplicationLookup applications,
            AuditRecorder audit, Clock clock) {
        this.checklists = checklists;
        this.applications = applications;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public ChecklistView execute(CurrentUser me, UUID categoryId, List<ItemSpec> specs) {
        if (!me.is(Role.ADMIN)) {
            throw DocVerifyException.forbidden("Only an admin can publish a checklist.");
        }
        if (!applications.categoryIsActive(categoryId)) {
            throw DocVerifyException.notFound("Admission category not found.");
        }
        Set<DocumentType> seen = EnumSet.noneOf(DocumentType.class);
        List<ChecklistItem> items = new ArrayList<>();
        for (ItemSpec spec : specs) {
            if (!seen.add(spec.documentType())) {
                throw DocVerifyException.badRequest("duplicate-document-type", "Duplicate document type",
                        spec.documentType() + " appears twice in the checklist.");
            }
            items.add(ChecklistItem.of(spec.documentType(), spec.required(), items.size() + 1, spec.description()));
        }

        int next = checklists.maxVersionNo(categoryId) + 1;
        checklists.deactivateAll(categoryId);
        Checklist saved = checklists.save(Checklist.publish(categoryId, next, LocalDate.now(clock), items, clock.instant()));
        audit.record(me, "CHECKLIST_PUBLISHED", "CHECKLIST", saved.getId(), "category=" + categoryId + " version=" + next);
        return ChecklistView.from(saved);
    }
}