package com.college.docverify.notification.application;

import com.college.docverify.admission.application.ApplicationQueries;
import com.college.docverify.admission.application.ApplicationView;
import com.college.docverify.identity.application.UserDirectory;
import com.college.docverify.notification.domain.Channel;
import com.college.docverify.notification.domain.OutboxEvent;
import com.college.docverify.notification.domain.OutboxEventRepository;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Polls the outbox and turns each event into an email or SMS to the applicant.
 * A failure stays in the outbox and is retried with a growing wait, up to max attempts.
 */
@Component
public class OutboxDispatcher {

    private static final Logger log = LoggerFactory.getLogger(OutboxDispatcher.class);
    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };
    private static final int BATCH_SIZE = 20;

    private final OutboxEventRepository outbox;
    private final ApplicationQueries applications;
    private final UserDirectory users;
    private final NotificationService notifications;
    private final Clock clock;
    private final int maxAttempts;

    public OutboxDispatcher(OutboxEventRepository outbox, ApplicationQueries applications, UserDirectory users,
            NotificationService notifications, Clock clock,
            @Value("${docverify.notification.outbox-max-attempts:5}") int maxAttempts) {
        this.outbox = outbox;
        this.applications = applications;
        this.users = users;
        this.notifications = notifications;
        this.clock = clock;
        this.maxAttempts = maxAttempts;
    }

    @Scheduled(fixedDelayString = "${docverify.notification.outbox-poll-interval-ms:2000}",
            initialDelayString = "${docverify.notification.outbox-initial-delay-ms:3000}")
    public void dispatch() {
        try {
            for (OutboxEvent event : outbox.findDue(clock.instant(), BATCH_SIZE)) {
                process(event);
            }
        } catch (RuntimeException e) {
            log.warn("Outbox poll failed: {}", e.getMessage());
        }
    }

    private void process(OutboxEvent event) {
        try {
            if (event.getAggregateId() == null) {
                throw new IllegalStateException("Outbox event has no aggregateId.");
            }
            ApplicationView application = applications.applicationForSystem(event.getAggregateId());
            UserDirectory.UserContact applicant = users.contact(application.applicantId());
            Channel channel;
            String recipient;
            if (applicant.email() != null && !applicant.email().isBlank()) {
                channel = Channel.EMAIL;
                recipient = applicant.email();
            } else if (applicant.mobile() != null && !applicant.mobile().isBlank()) {
                channel = Channel.SMS;
                recipient = applicant.mobile();
            } else {
                throw new IllegalStateException("Applicant has no email or mobile number.");
            }

            Map<String, String> params = new LinkedHashMap<>();
            params.put("applicationId", application.id().toString());
            params.put("applicantName", application.applicantName() == null ? "" : application.applicantName());
            params.put("category", application.categoryName());

            String template = switch (event.getEventType()) {
                case "APPLICATION_SUBMITTED" -> "APPLICATION_SUBMITTED";
                case "DECISION_RECORDED" -> decisionTemplate(event);
                default -> throw new IllegalStateException("Unknown outbox event type: " + event.getEventType());
            };
            if (event.getEventType().equals("DECISION_RECORDED")) {
                Map<String, Object> data = MAPPER.readValue(event.getPayload(), MAP_TYPE);
                params.put("reason", String.valueOf(data.getOrDefault("reason", "")));
                Object deadline = data.get("correctionDeadline");
                if (deadline != null) {
                    params.put("deadline", String.valueOf(deadline));
                }
            }
            notifications.deliver(event.getId(), channel, recipient, template, params);
            event.markProcessed(clock.instant());
            outbox.save(event);
            log.info("Outbox event {} ({}) sent as {} by {}", event.getId(), event.getEventType(), template, channel);
        } catch (RuntimeException e) {
            log.warn("Outbox event {} could not be sent: {}", event.getId(), e.getMessage());
            event.markFailed(String.valueOf(e.getMessage()), maxAttempts, clock.instant());
            outbox.save(event);
        }
    }

    private static String decisionTemplate(OutboxEvent event) {
        Map<String, Object> data = MAPPER.readValue(event.getPayload(), MAP_TYPE);
        String outcome = String.valueOf(data.get("outcome"));
        return switch (outcome) {
            case "REQUEST_CORRECTION" -> "CORRECTION_REQUESTED";
            case "APPROVE" -> "APPLICATION_APPROVED";
            case "REJECT" -> "APPLICATION_REJECTED";
            default -> throw new IllegalStateException("Unknown decision outcome: " + outcome);
        };
    }
}
