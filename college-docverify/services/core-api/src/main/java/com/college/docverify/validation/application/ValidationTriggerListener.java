package com.college.docverify.validation.application;

import com.college.docverify.admission.application.ApplicationSubmittedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Runs the validation pipeline only after the submission is committed, so it never sees uncommitted data. */
@Component
public class ValidationTriggerListener {

    private static final Logger log = LoggerFactory.getLogger(ValidationTriggerListener.class);

    private final ValidationTrigger trigger;

    public ValidationTriggerListener(ValidationTrigger trigger) {
        this.trigger = trigger;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmitted(ApplicationSubmittedEvent event) {
        try {
            trigger.afterSubmission(event.applicationId());
        } catch (RuntimeException e) {
            log.error("Validation pipeline failed for application {}", event.applicationId(), e);
        }
    }
}
