package com.college.docverify.notification.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in notification.infrastructure. */
public interface OutboxEventRepository {

    OutboxEvent save(OutboxEvent event);

    Optional<OutboxEvent> findById(UUID id);

    /** PENDING events whose next attempt time has come, oldest first. */
    List<OutboxEvent> findDue(Instant now, int limit);
}
