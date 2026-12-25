package com.college.docverify.validation.infrastructure;

import com.college.docverify.validation.domain.ValidationRun;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataValidationRunRepository extends JpaRepository<ValidationRun, UUID> {

    Optional<ValidationRun> findFirstByApplicationIdOrderByStartedAtDesc(UUID applicationId);
}
