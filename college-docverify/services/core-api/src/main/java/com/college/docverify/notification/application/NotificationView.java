package com.college.docverify.notification.application;

import com.college.docverify.notification.domain.NotificationRecord;
import java.time.Instant;
import java.util.UUID;

/** One notification row for the admin and auditor view. */
public record NotificationView(UUID id, UUID outboxEventId, String channel, String template, String recipient,
        String status, String payload, String error, Instant createdAt, Instant processedAt) {

    static NotificationView from(NotificationRecord r) {
        return new NotificationView(r.getId(), r.getOutboxEventId(), r.getChannel().name(), r.getTemplate(),
                r.getRecipient(), r.getStatus().name(), r.getPayload(), r.getError(), r.getCreatedAt(),
                r.getProcessedAt());
    }
}
