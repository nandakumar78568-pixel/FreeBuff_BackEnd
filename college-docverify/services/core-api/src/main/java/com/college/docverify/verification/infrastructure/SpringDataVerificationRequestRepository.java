package com.college.docverify.verification.infrastructure;

import com.college.docverify.verification.domain.VerificationRequest;
import com.college.docverify.verification.domain.VerificationStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SpringDataVerificationRequestRepository extends JpaRepository<VerificationRequest, UUID> {

    Page<VerificationRequest> findByStatus(VerificationStatus status, Pageable pageable);

    @Query("select v.status, count(v) from VerificationRequest v group by v.status")
    List<Object[]> groupByStatus();
}
