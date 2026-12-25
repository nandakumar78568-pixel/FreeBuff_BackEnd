package com.college.docverify.verification.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Starts the provider call only after the request row is committed. */
@Component
public class VerificationRequestListener {

    private static final Logger log = LoggerFactory.getLogger(VerificationRequestListener.class);

    private final VerificationRunner runner;

    public VerificationRequestListener(VerificationRunner runner) {
        this.runner = runner;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRequested(VerificationRequestedEvent event) {
        try {
            runner.run(event.requestId());
        } catch (RuntimeException e) {
            log.error("Verification request {} failed", event.requestId(), e);
        }
    }
}
