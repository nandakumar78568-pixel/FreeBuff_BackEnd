package com.college.docverify.audit.domain;

import java.util.UUID;

/** Optional filters; null means "any". */
public record AuditSearch(UUID actorId, String entityType, UUID entityId, String action) {
}
