package com.college.docverify.review.infrastructure;

import com.college.docverify.review.domain.Decision;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataDecisionRepository extends JpaRepository<Decision, UUID> {

    List<Decision> findAllByApplicationIdOrderByDecidedAtDesc(UUID applicationId);
}
