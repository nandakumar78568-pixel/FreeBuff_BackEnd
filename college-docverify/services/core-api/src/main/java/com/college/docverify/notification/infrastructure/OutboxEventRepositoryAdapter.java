package com.college.docverify.notification.infrastructure;

import com.college.docverify.notification.domain.OutboxEvent;
import com.college.docverify.notification.domain.OutboxEventRepository;
import com.college.docverify.notification.domain.OutboxStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
class OutboxEventRepositoryAdapter implements OutboxEventRepository {

    private final SpringDataOutboxEventRepository jpa;

    OutboxEventRepositoryAdapter(SpringDataOutboxEventRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public OutboxEvent save(OutboxEvent event) {
        return jpa.saveAndFlush(event);
    }

    @Override
    public Optional<OutboxEvent> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public List<OutboxEvent> findDue(Instant now, int limit) {
        return jpa.findByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(OutboxStatus.PENDING, now,
                PageRequest.of(0, limit));
    }
}
