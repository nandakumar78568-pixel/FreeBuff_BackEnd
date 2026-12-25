package com.college.docverify.validation.application;

import com.college.docverify.admission.application.ApplicationQueries;
import com.college.docverify.admission.application.ApplicationView;
import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.documents.application.DocumentAnalysis;
import com.college.docverify.documents.application.DocumentSnapshot;
import com.college.docverify.documents.application.ExtractedFieldView;
import com.college.docverify.findings.application.FindingCategory;
import com.college.docverify.findings.application.FindingDraft;
import com.college.docverify.findings.application.FindingEvidence;
import com.college.docverify.findings.application.FindingRecorder;
import com.college.docverify.findings.application.FindingSeverity;
import com.college.docverify.validation.domain.CrossDocumentMatchEvaluator;
import com.college.docverify.validation.domain.DocumentData;
import com.college.docverify.validation.domain.DocumentExpiryEvaluator;
import com.college.docverify.validation.domain.Evaluation;
import com.college.docverify.validation.domain.FieldData;
import com.college.docverify.validation.domain.MissingFieldEvaluator;
import com.college.docverify.validation.domain.RequiredDocumentEvaluator;
import com.college.docverify.validation.domain.ResultOutcome;
import com.college.docverify.validation.domain.Rule;
import com.college.docverify.validation.domain.RuleContext;
import com.college.docverify.validation.domain.RuleEngine;
import com.college.docverify.validation.domain.RuleRepository;
import com.college.docverify.validation.domain.RuleType;
import com.college.docverify.validation.domain.ValidationResult;
import com.college.docverify.validation.domain.ValidationRun;
import com.college.docverify.validation.domain.ValidationRunRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Evaluates every active rule for one application, saves the results and raises advisory findings
 * for failed rules. The rule set version is written on the run, so every report can be reproduced.
 */
@Service
public class RunValidation {

    private final ApplicationQueries applications;
    private final DocumentAnalysis documents;
    private final RuleRepository rules;
    private final ValidationRunRepository runs;
    private final FindingRecorder findings;
    private final AuditRecorder audit;
    private final Clock clock;
    private final RuleEngine engine;

    public RunValidation(ApplicationQueries applications, DocumentAnalysis documents, RuleRepository rules,
            ValidationRunRepository runs, FindingRecorder findings, AuditRecorder audit, Clock clock) {
        this.applications = applications;
        this.documents = documents;
        this.rules = rules;
        this.runs = runs;
        this.findings = findings;
        this.audit = audit;
        this.clock = clock;
        this.engine = new RuleEngine(List.of(
                new RequiredDocumentEvaluator(),
                new MissingFieldEvaluator(),
                new DocumentExpiryEvaluator(),
                new CrossDocumentMatchEvaluator()));
    }

    /** POST /applications/{id}/validation-runs. The caller must be able to read the application. */
    @Transactional
    public ValidationRunView execute(CurrentUser me, UUID applicationId) {
        ApplicationView application = applications.get(me, applicationId);
        return run(application, me);
    }

    /** Used after an AI analysis result arrives: no logged-in person, the system runs the rules. */
    @Transactional
    public ValidationRunView executeForSystem(UUID applicationId) {
        ApplicationView application = applications.applicationForSystem(applicationId);
        return run(application, null);
    }

    ValidationRunView run(ApplicationView application, CurrentUser actor) {
        Instant start = clock.instant();
        List<Rule> activeRules = rules.findActive();
        String ruleSetVersion = ruleSetVersion(activeRules);
        ValidationRun run = runs.saveRun(ValidationRun.start(application.id(), ruleSetVersion, start));

        RuleContext context = buildContext(application);
        List<Evaluation> evaluations = engine.evaluate(activeRules, context);

        List<ValidationResult> results = new ArrayList<>();
        List<FindingDraft> drafts = new ArrayList<>();
        int failed = 0;
        for (Evaluation evaluation : evaluations) {
            results.add(ValidationResult.of(run.getId(), evaluation.rule(), evaluation.outcome().outcome(),
                    evaluation.outcome().message(), evaluation.outcome().documentId(), start));
            if (evaluation.outcome().outcome() == ResultOutcome.FAIL) {
                failed++;
                drafts.add(toFinding(evaluation.rule(), evaluation.outcome()));
            }
        }
        runs.saveResults(results);
        List<UUID> findingIds = findings.raiseAll(application.id(), run.getId(), drafts);

        run.complete(evaluations.size(), failed, findingIds.size(), clock.instant());
        ValidationRun saved = runs.saveRun(run);
        audit.record(actor, "VALIDATION_RUN_COMPLETED", "APPLICATION", application.id(),
                "run=" + saved.getId() + " rules=" + evaluations.size() + " failed=" + failed
                        + " findings=" + findingIds.size());
        return ValidationRunView.from(saved);
    }

    /** The rule set version is a stable fingerprint of the active rules and their versions. */
    private static String ruleSetVersion(List<Rule> rules) {
        String fingerprint = rules.stream()
                .map(r -> r.code() + "@" + r.version())
                .sorted()
                .collect(Collectors.joining(","));
        if (fingerprint.length() <= 100) {
            return fingerprint.isEmpty() ? "no-rules" : fingerprint;
        }
        return "rules-" + rules.size() + "-" + Integer.toHexString(fingerprint.hashCode());
    }

    private RuleContext buildContext(ApplicationView application) {
        List<DocumentSnapshot> snapshots = documents.documents(application.id());
        Map<UUID, List<FieldData>> fieldsByDocument = new HashMap<>();
        for (ExtractedFieldView field : documents.extractedFields(application.id())) {
            fieldsByDocument.computeIfAbsent(field.documentId(), k -> new ArrayList<>())
                    .add(new FieldData(field.field(), field.value(), field.confidence(), field.page(),
                            field.box()));
        }
        List<DocumentData> data = snapshots.stream()
                .map(s -> new DocumentData(s.documentId(), s.type(),
                        fieldsByDocument.getOrDefault(s.documentId(), List.of())))
                .toList();
        return new RuleContext(application.applicantName(), application.dateOfBirth(), application.parentName(),
                data, LocalDate.now(clock));
    }

    private static FindingDraft toFinding(Rule rule, com.college.docverify.validation.domain.RuleOutcome outcome) {
        List<FindingEvidence> evidence = outcome.evidence().stream()
                .map(e -> new FindingEvidence(e.documentId(), e.field(), e.value(), e.page(), e.box(),
                        e.confidence()))
                .toList();
        return new FindingDraft(outcome.documentId(), categoryFor(rule.type()), severityFor(rule.severity()),
                outcome.message(), evidence);
    }

    private static FindingCategory categoryFor(RuleType type) {
        return switch (type) {
            case REQUIRED_DOCUMENT -> FindingCategory.MISSING_DOCUMENT;
            case MISSING_FIELD -> FindingCategory.MISSING_FIELD;
            case DOCUMENT_EXPIRY -> FindingCategory.EXPIRED_DOCUMENT;
            case CROSS_DOCUMENT_MATCH -> FindingCategory.DATA_MISMATCH;
        };
    }

    private static FindingSeverity severityFor(String severity) {
        try {
            return FindingSeverity.valueOf(severity);
        } catch (RuntimeException e) {
            return FindingSeverity.MEDIUM;
        }
    }

}
