package com.college.docverify.audit.application;

import com.college.docverify.audit.domain.AuditEvent;
import java.time.Instant;
import java.util.UUID;

public record AuditEventView(UUID id, UUID actorId, String actorRole, String action, String entityType,
        UUID entityId, String details, Instant occurredAt, String ip, String traceId) {

    static AuditEventView from(AuditEvent e) {
        return new AuditEventView(e.getId(), e.getActorId(), e.getActorRole(), e.getAction(), e.getEntityType(),
                e.getEntityId(), e.getDetails(), e.getOccurredAt(), e.getIp(), e.getTraceId());
    }
}
