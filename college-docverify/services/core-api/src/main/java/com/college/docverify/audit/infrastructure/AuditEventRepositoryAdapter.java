package com.college.docverify.audit.infrastructure;

import com.college.docverify.audit.domain.AuditEvent;
import com.college.docverify.audit.domain.AuditEventRepository;
import com.college.docverify.audit.domain.AuditSearch;
import com.college.docverify.common.paging.PageResult;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
class AuditEventRepositoryAdapter implements AuditEventRepository {

    private final SpringDataAuditEventRepository jpa;

    AuditEventRepositoryAdapter(SpringDataAuditEventRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public AuditEvent save(AuditEvent event) {
        return jpa.save(event);
    }

    @Override
    public PageResult<AuditEvent> search(AuditSearch search, int page, int size) {
        Specification<AuditEvent> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search.actorId() != null) {
                predicates.add(cb.equal(root.get("actorId"), search.actorId()));
            }
            if (search.entityType() != null) {
                predicates.add(cb.equal(root.get("entityType"), search.entityType()));
            }
            if (search.entityId() != null) {
                predicates.add(cb.equal(root.get("entityId"), search.entityId()));
            }
            if (search.action() != null) {
                predicates.add(cb.equal(root.get("action"), search.action()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<AuditEvent> result = jpa.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt")));
        return new PageResult<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }
}
