package com.college.docverify.findings.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.findings.domain.Finding;
import com.college.docverify.findings.domain.FindingRepository;
import com.college.docverify.findings.domain.FindingStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The only way other modules raise findings. Findings are always advisory: they never change an
 * application status. A person confirms or dismisses them later.
 */
@Service
public class FindingRecorder {

    private final FindingRepository findings;
    private final AuditRecorder audit;
    private final Clock clock;

    public FindingRecorder(FindingRepository findings, AuditRecorder audit, Clock clock) {
        this.findings = findings;
        this.audit = audit;
        this.clock = clock;
    }

    /**
     * Saves every draft and returns the new finding ids. runId may be null (for example a photo check).
     * A draft that matches an OPEN finding of the same application (category, document, reason) is
     * skipped, because validation runs again after every AI result and must not pile up copies.
     */
    @Transactional
    public List<UUID> raiseAll(UUID applicationId, UUID runId, List<FindingDraft> drafts) {
        if (drafts == null || drafts.isEmpty()) {
            return List.of();
        }
        Set<String> open = new HashSet<>();
        for (Finding f : findings.findByApplication(applicationId)) {
            if (f.getStatus() == FindingStatus.OPEN) {
                open.add(key(f.getDocumentId(), f.getCategory(), f.getReason()));
            }
        }
        Instant now = clock.instant();
        List<Finding> rows = new ArrayList<>();
        for (FindingDraft d : drafts) {
            String key = key(d.documentId(), d.category().name(), d.reason());
            if (!open.add(key)) {
                continue;
            }
            rows.add(Finding.open(applicationId, runId, d.documentId(), d.category().name(), d.severity().name(),
                    d.reason(), EvidenceCodec.write(d.evidence()), now));
        }
        if (rows.isEmpty()) {
            return List.of();
        }
        List<Finding> saved = findings.saveAll(rows);
        List<UUID> ids = new ArrayList<>();
        for (Finding f : saved) {
            ids.add(f.getId());
            audit.record(null, "FINDING_RAISED", "FINDING", f.getId(),
                    "category=" + f.getCategory() + " severity=" + f.getSeverity());
        }
        return ids;
    }

    private static String key(UUID documentId, String category, String reason) {
        return documentId + "|" + category + "|" + reason;
    }
}
