package com.college.docverify.validation.application;

import com.college.docverify.admission.application.ApplicationQueries;
import com.college.docverify.admission.application.ApplicationView;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.documents.application.DocumentAnalysis;
import com.college.docverify.documents.application.DocumentSnapshot;
import com.college.docverify.validation.domain.AiAnalysisClient;
import com.college.docverify.validation.domain.AnalysisJob;
import com.college.docverify.validation.domain.AnalysisJobResult;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Sends one analysis job per current document file to the AI service. No database transaction is
 * held open while the HTTP call runs; a down AI service only produces a rejected result and an audit row.
 */
@Service
public class SubmitAnalysisJobs {

    private final ApplicationQueries applications;
    private final DocumentAnalysis documents;
    private final AiAnalysisClient aiClient;
    private final AuditRecorder audit;

    public SubmitAnalysisJobs(ApplicationQueries applications, DocumentAnalysis documents, AiAnalysisClient aiClient,
            AuditRecorder audit) {
        this.applications = applications;
        this.documents = documents;
        this.aiClient = aiClient;
        this.audit = audit;
    }

    public List<AnalysisJobResult> execute(CurrentUser me, UUID applicationId) {
        ApplicationView application = applications.get(me, applicationId);
        return submit(application.id(), me);
    }

    public List<AnalysisJobResult> submitForSystem(UUID applicationId) {
        return submit(applicationId, null);
    }

    private List<AnalysisJobResult> submit(UUID applicationId, CurrentUser actor) {
        List<AnalysisJobResult> results = new ArrayList<>();
        int accepted = 0;
        for (DocumentSnapshot doc : documents.documents(applicationId)) {
            if (doc.versionId() == null) {
                continue;
            }
            AnalysisJob job = new AnalysisJob(UUID.randomUUID(), applicationId, doc.documentId(), doc.type(),
                    doc.versionId(), doc.versionNo(), doc.storageKey(), doc.mime(), doc.sha256(), null);
            AnalysisJobResult result = aiClient.submitAnalysis(job);
            results.add(result);
            if (result.accepted()) {
                accepted++;
            }
        }
        audit.record(actor, "ANALYSIS_JOBS_SUBMITTED", "APPLICATION", applicationId,
                "submitted=" + results.size() + " accepted=" + accepted);
        return results;
    }
}
