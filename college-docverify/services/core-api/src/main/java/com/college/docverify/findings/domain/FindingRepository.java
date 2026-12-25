package com.college.docverify.findings.domain;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in findings.infrastructure. */
public interface FindingRepository {

    Finding save(Finding finding);

    List<Finding> saveAll(List<Finding> findings);

    Optional<Finding> findById(UUID id);

    List<Finding> findByApplication(UUID applicationId);

    List<Finding> findByRun(UUID runId);

    /** Open findings of many applications at once (review queue priority). */
    List<Finding> findByApplicationsAndStatus(Collection<UUID> applicationIds, FindingStatus status);

    /** Finding count per severity name (HIGH, MEDIUM, LOW) for one status. */
    Map<String, Long> countBySeverity(FindingStatus status);
}
