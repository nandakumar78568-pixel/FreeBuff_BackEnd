package com.college.docverify.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One message handed to the email or SMS adapter. Keeps what was sent, to whom and if it worked. */
@Entity
@Table(name = "notifications")
public class NotificationRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "outbox_event_id", updatable = false)
    private UUID outboxEventId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 16)
    private Channel channel;

    @Column(nullable = false, updatable = false, length = 64)
    private String template;

    @Column(nullable = false, updatable = false, length = 254)
    private String recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 16)
    private NotificationStatus status;

    /** JSON object of template params. Never put secrets or OTP codes here. */
    @Column(nullable = false, updatable = false)
    private String payload;

    @Column(updatable = false)
    private String error;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "processed_at", updatable = false)
    private Instant processedAt;

    protected NotificationRecord() {
    }

    public static NotificationRecord of(UUID outboxEventId, Channel channel, String template, String recipient,
            NotificationStatus status, String payload, String error, Instant now) {
        NotificationRecord record = new NotificationRecord();
        record.outboxEventId = outboxEventId;
        record.channel = channel;
        record.template = template;
        record.recipient = recipient;
        record.status = status;
        record.payload = payload;
        record.error = error;
        record.createdAt = now;
        record.processedAt = now;
        return record;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOutboxEventId() {
        return outboxEventId;
    }

    public Channel getChannel() {
        return channel;
    }

    public String getTemplate() {
        return template;
    }

    public String getRecipient() {
        return recipient;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public String getPayload() {
        return payload;
    }

    public String getError() {
        return error;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}
