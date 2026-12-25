package com.college.docverify.findings.infrastructure;

import com.college.docverify.findings.domain.Finding;
import com.college.docverify.findings.domain.FindingStatus;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataFindingRepository extends JpaRepository<Finding, UUID> {

    List<Finding> findAllByApplicationIdOrderByCreatedAtAsc(UUID applicationId);

    List<Finding> findAllByRunIdOrderByCreatedAtAsc(UUID runId);

    List<Finding> findAllByApplicationIdInAndStatus(Collection<UUID> applicationIds, FindingStatus status);

    @Query("select f.severity, count(f) from Finding f where f.status = :status group by f.severity")
    List<Object[]> groupBySeverity(@Param("status") FindingStatus status);
}
