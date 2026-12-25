package com.college.docverify.verification.infrastructure;

import com.college.docverify.common.paging.PageResult;
import com.college.docverify.verification.domain.VerificationRequest;
import com.college.docverify.verification.domain.VerificationRequestRepository;
import com.college.docverify.verification.domain.VerificationStatus;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
class VerificationRequestRepositoryAdapter implements VerificationRequestRepository {

    private final SpringDataVerificationRequestRepository jpa;

    VerificationRequestRepositoryAdapter(SpringDataVerificationRequestRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public VerificationRequest save(VerificationRequest request) {
        return jpa.saveAndFlush(request);
    }

    @Override
    public Optional<VerificationRequest> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public PageResult<VerificationRequest> search(VerificationStatus status, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "requestedAt"));
        Page<VerificationRequest> result = status == null
                ? jpa.findAll(pageRequest)
                : jpa.findByStatus(status, pageRequest);
        return new PageResult<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Override
    public Map<String, Long> countByStatus() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Object[] row : jpa.groupByStatus()) {
            counts.put(((VerificationStatus) row[0]).name(), ((Number) row[1]).longValue());
        }
        return counts;
    }
}
