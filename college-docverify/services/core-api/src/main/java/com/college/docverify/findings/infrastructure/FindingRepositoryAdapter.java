package com.college.docverify.findings.infrastructure;

import com.college.docverify.findings.domain.Finding;
import com.college.docverify.findings.domain.FindingRepository;
import com.college.docverify.findings.domain.FindingStatus;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class FindingRepositoryAdapter implements FindingRepository {

    private final SpringDataFindingRepository jpa;

    FindingRepositoryAdapter(SpringDataFindingRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Finding save(Finding finding) {
        return jpa.saveAndFlush(finding);
    }

    @Override
    public List<Finding> saveAll(List<Finding> findings) {
        return jpa.saveAllAndFlush(findings);
    }

    @Override
    public Optional<Finding> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public List<Finding> findByApplication(UUID applicationId) {
        return jpa.findAllByApplicationIdOrderByCreatedAtAsc(applicationId);
    }

    @Override
    public List<Finding> findByRun(UUID runId) {
        return jpa.findAllByRunIdOrderByCreatedAtAsc(runId);
    }

    @Override
    public List<Finding> findByApplicationsAndStatus(Collection<UUID> applicationIds, FindingStatus status) {
        if (applicationIds.isEmpty()) {
            return List.of();
        }
        return jpa.findAllByApplicationIdInAndStatus(applicationIds, status);
    }

    @Override
    public Map<String, Long> countBySeverity(FindingStatus status) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Object[] row : jpa.groupBySeverity(status)) {
            counts.put((String) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }
}
