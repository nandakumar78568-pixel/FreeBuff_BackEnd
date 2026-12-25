package com.college.docverify.validation.application;

import com.college.docverify.admission.application.ApplicationWorkflow;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The pipeline that runs after an application is submitted: evaluate the Core rules, move the
 * application to PROCESSING, then ask the AI service to analyse each uploaded file.
 * Results from the AI service run the rules again and move the application to UNDER_REVIEW.
 */
@Service
public class ValidationTrigger {

    private static final Logger log = LoggerFactory.getLogger(ValidationTrigger.class);

    private final RunValidation runValidation;
    private final SubmitAnalysisJobs analysisJobs;
    private final ApplicationWorkflow workflow;
    private final TransactionTemplate newTransaction;

    public ValidationTrigger(RunValidation runValidation, SubmitAnalysisJobs analysisJobs,
            ApplicationWorkflow workflow, PlatformTransactionManager transactionManager) {
        this.runValidation = runValidation;
        this.analysisJobs = analysisJobs;
        this.workflow = workflow;
        this.newTransaction = new TransactionTemplate(transactionManager);
        // AFTER_COMMIT runs while the finished transaction is still bound to this thread;
        // a new transaction is needed, or the repositories see no active transaction.
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void afterSubmission(UUID applicationId) {
        newTransaction.executeWithoutResult(status -> {
            runValidation.executeForSystem(applicationId);
            workflow.beginProcessing(applicationId);
        });
        var results = analysisJobs.submitForSystem(applicationId);
        long rejected = results.stream().filter(r -> !r.accepted()).count();
        if (rejected > 0) {
            log.warn("{} analysis job(s) for application {} were not accepted by the AI service", rejected,
                    applicationId);
        }
    }
}
