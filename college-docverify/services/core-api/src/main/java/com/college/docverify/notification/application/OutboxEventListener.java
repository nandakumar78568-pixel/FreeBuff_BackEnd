package com.college.docverify.notification.application;

import com.college.docverify.admission.application.ApplicationSubmittedEvent;
import com.college.docverify.review.application.DecisionRecordedEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Domain events become outbox rows here. The listener is synchronous, so it runs inside the
 * transaction that published the event: the outbox row commits with the change.
 */
@Component
public class OutboxEventListener {

    private final OutboxRecorder outbox;

    public OutboxEventListener(OutboxRecorder outbox) {
        this.outbox = outbox;
    }

    @EventListener
    public void onApplicationSubmitted(ApplicationSubmittedEvent event) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("applicationId", event.applicationId().toString());
        outbox.record("APPLICATION_SUBMITTED", "APPLICATION", event.applicationId(), payload);
    }

    @EventListener
    public void onDecisionRecorded(DecisionRecordedEvent event) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("applicationId", event.applicationId().toString());
        payload.put("decisionId", event.decisionId().toString());
        payload.put("outcome", event.outcome());
        payload.put("reason", event.reason());
        if (event.correctionDeadline() != null) {
            payload.put("correctionDeadline", event.correctionDeadline().toString());
        }
        payload.put("reviewerId", event.reviewerId().toString());
        outbox.record("DECISION_RECORDED", "APPLICATION", event.applicationId(), payload);
    }
}
