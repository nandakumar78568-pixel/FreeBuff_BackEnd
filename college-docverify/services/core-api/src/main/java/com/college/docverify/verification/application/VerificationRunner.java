package com.college.docverify.verification.application;

import com.college.docverify.admission.application.ApplicationQueries;
import com.college.docverify.admission.application.ApplicationView;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.model.ConsentPurpose;
import com.college.docverify.consent.application.ConsentQueries;
import com.college.docverify.documents.application.DocumentAnalysis;
import com.college.docverify.documents.application.DocumentSnapshot;
import com.college.docverify.documents.application.ExtractedFieldView;
import com.college.docverify.verification.domain.VerificationContext;
import com.college.docverify.verification.domain.VerificationProvider;
import com.college.docverify.verification.domain.VerificationRequest;
import com.college.docverify.verification.domain.VerificationRequestRepository;
import com.college.docverify.verification.domain.VerificationResult;
import com.college.docverify.verification.domain.VerificationStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs one verification request: load the facts, call the provider OUTSIDE any transaction
 * (timeouts and retries belong there), then store the result and move the document status.
 */
@Service
public class VerificationRunner {

    private record Prepared(UUID requestId, VerificationRequest request, VerificationProvider provider,
            VerificationContext context) {
    }

    private final VerificationRequestRepository requests;
    private final DocumentAnalysis documents;
    private final ApplicationQueries applications;
    private final ConsentQueries consents;
    private final List<VerificationProvider> providers;
    private final AuditRecorder audit;
    private final Clock clock;
    private final TransactionTemplate tx;

    public VerificationRunner(VerificationRequestRepository requests, DocumentAnalysis documents,
            ApplicationQueries applications, ConsentQueries consents, List<VerificationProvider> providers,
            AuditRecorder audit, Clock clock, PlatformTransactionManager transactionManager) {
        this.requests = requests;
        this.documents = documents;
        this.applications = applications;
        this.consents = consents;
        this.providers = providers;
        this.audit = audit;
        this.clock = clock;
        this.tx = new TransactionTemplate(transactionManager);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void run(UUID requestId) {
        Prepared prepared = tx.execute(status -> prepare(requestId));
        if (prepared == null) {
            return;
        }
        VerificationResult result;
        if (prepared.provider() == null) {
            result = VerificationResult.unavailable(
                    "Provider " + prepared.request().getProvider() + " is not registered.", 0);
        } else {
            try {
                result = prepared.provider().verify(prepared.context());
                if (result == null) {
                    result = VerificationResult.unavailable("Provider returned no result.", 0);
                }
            } catch (RuntimeException e) {
                result = VerificationResult.unavailable("Provider error: " + e.getMessage(), 0);
            }
        }
        VerificationResult finalResult = result;
        tx.executeWithoutResult(status -> save(requestId, finalResult));
    }

    private Prepared prepare(UUID requestId) {
        VerificationRequest request = requests.findById(requestId).orElse(null);
        if (request == null || request.getStatus() != VerificationStatus.PENDING) {
            return null;
        }
        DocumentSnapshot document = documents.document(request.getDocumentId());
        ApplicationView application = applications.applicationForSystem(request.getApplicationId());
        boolean consent = consents.hasActive(application.applicantId(), ConsentPurpose.DIGILOCKER_FETCH);
        Map<String, String> fields = new HashMap<>();
        for (ExtractedFieldView field : documents.extractedFields(request.getApplicationId())) {
            if (field.documentId().equals(document.documentId()) && field.value() != null
                    && !field.value().isBlank()) {
                fields.putIfAbsent(field.field(), field.value());
            }
        }
        VerificationContext context = new VerificationContext(request.getId(), document.documentId(),
                request.getApplicationId(), application.applicantId(), document.type(), document.versionId(),
                document.mime(), document.sha256(), consent, fields);
        VerificationProvider provider = providers.stream()
                .filter(p -> p.name().equals(request.getProvider()))
                .findFirst().orElse(null);
        return new Prepared(requestId, request, provider, context);
    }

    private void save(UUID requestId, VerificationResult result) {
        VerificationRequest request = requests.findById(requestId).orElse(null);
        if (request == null || request.getStatus() != VerificationStatus.PENDING) {
            return;
        }
        Instant now = clock.instant();
        request.complete(result, now);
        requests.save(request);
        documents.updateStatus(request.getDocumentId(), result.status().name());
        audit.record(null, "VERIFICATION_COMPLETED", "DOCUMENT", request.getDocumentId(),
                "request=" + request.getId() + " provider=" + request.getProvider() + " status="
                        + result.status() + " attempts=" + request.getAttempts()
                        + (result.sourceRef() == null ? "" : " sourceRef=" + result.sourceRef()));
    }
}
