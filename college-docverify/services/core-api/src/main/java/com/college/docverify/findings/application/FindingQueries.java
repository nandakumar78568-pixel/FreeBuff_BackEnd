package com.college.docverify.findings.application;

import com.college.docverify.admission.application.ApplicationLookup;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.findings.domain.Finding;
import com.college.docverify.findings.domain.FindingRepository;
import com.college.docverify.findings.domain.FindingStatus;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** GET /applications/{id}/findings. Applicants see the findings of their own application. */
@Service
public class FindingQueries {

    /** Open finding counts for one application (used by the review queue priority). */
    public record FindingCounts(int open, int openHigh) {
    }

    private final FindingRepository findings;
    private final ApplicationLookup applications;

    public FindingQueries(FindingRepository findings, ApplicationLookup applications) {
        this.findings = findings;
        this.applications = applications;
    }

    @Transactional(readOnly = true)
    public List<FindingView> listForApplication(CurrentUser me, UUID applicationId) {
        applications.requireReadable(me, applicationId);
        return findings.findByApplication(applicationId).stream().map(FindingViews::from).toList();
    }

    @Transactional(readOnly = true)
    public FindingView get(CurrentUser me, UUID findingId) {
        Finding finding = findings.findById(findingId)
                .orElseThrow(() -> DocVerifyException.notFound("Finding not found."));
        applications.requireReadable(me, finding.getApplicationId());
        return FindingViews.from(finding);
    }

    /** Open and open-HIGH finding counts per application. Applications with no findings are absent. */
    @Transactional(readOnly = true)
    public Map<UUID, FindingCounts> openCounts(List<UUID> applicationIds) {
        Map<UUID, int[]> counts = new HashMap<>();
        for (Finding f : findings.findByApplicationsAndStatus(applicationIds, FindingStatus.OPEN)) {
            int[] c = counts.computeIfAbsent(f.getApplicationId(), k -> new int[2]);
            c[0]++;
            if ("HIGH".equals(f.getSeverity())) {
                c[1]++;
            }
        }
        Map<UUID, FindingCounts> result = new HashMap<>();
        counts.forEach((id, c) -> result.put(id, new FindingCounts(c[0], c[1])));
        return result;
    }

    /** Open findings by severity, for the dashboard. */
    @Transactional(readOnly = true)
    public FindingStats stats() {
        Map<String, Long> bySeverity = new LinkedHashMap<>();
        bySeverity.put("HIGH", 0L);
        bySeverity.put("MEDIUM", 0L);
        bySeverity.put("LOW", 0L);
        findings.countBySeverity(FindingStatus.OPEN).forEach(bySeverity::put);
        return new FindingStats(bySeverity);
    }
}
