package com.college.docverify.notification.application;

import com.college.docverify.notification.domain.OutboxEvent;
import com.college.docverify.notification.domain.OutboxEventRepository;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes an outbox row in the caller's transaction. That is the whole trick of the outbox pattern:
 * the row and the change it describes commit together, or neither does.
 */
@Service
public class OutboxRecorder {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final OutboxEventRepository outbox;
    private final Clock clock;

    public OutboxRecorder(OutboxEventRepository outbox, Clock clock) {
        this.outbox = outbox;
        this.clock = clock;
    }

    @Transactional
    public UUID record(String eventType, String aggregateType, UUID aggregateId, Map<String, Object> payload) {
        OutboxEvent event = OutboxEvent.pending(eventType, aggregateType, aggregateId,
                MAPPER.writeValueAsString(payload), clock.instant());
        return outbox.save(event).getId();
    }
}
