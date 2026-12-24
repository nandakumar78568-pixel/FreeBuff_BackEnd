package com.college.docverify.common.idempotency;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class IdempotencyStore {

    private final SpringDataIdempotencyRepository repository;

    public IdempotencyStore(SpringDataIdempotencyRepository repository) {
        this.repository = repository;
    }

    public Optional<IdempotencyRecord> find(UUID userId, String key) {
        return repository.findByUserIdAndIdemKey(userId, key);
    }

    /** Claims the key. Empty means another request already holds it (the unique constraint decides, so races are safe). */
    public Optional<UUID> tryBegin(UUID userId, String key, String method, String path, Instant now) {
        try {
            return Optional.of(repository.saveAndFlush(IdempotencyRecord.begin(userId, key, method, path, now)).getId());
        } catch (DataIntegrityViolationException e) {
            return Optional.empty();
        }
    }

    public void complete(UUID id, int status, String contentType, String location, String etag, String body, Instant now) {
        repository.findById(id).ifPresent(record -> {
            record.complete(status, contentType, location, etag, body, now);
            repository.save(record);
        });
    }

    public void delete(UUID id) {
        repository.deleteById(id);
    }

    @Transactional
    public int purgeOlderThan(Instant before) {
        return repository.deleteOlderThan(before);
    }
}