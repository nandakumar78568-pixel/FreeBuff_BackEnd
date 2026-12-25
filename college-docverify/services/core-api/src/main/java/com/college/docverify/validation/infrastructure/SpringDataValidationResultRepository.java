package com.college.docverify.validation.infrastructure;

import com.college.docverify.validation.domain.ValidationResult;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataValidationResultRepository extends JpaRepository<ValidationResult, UUID> {

    List<ValidationResult> findAllByRunIdOrderByCreatedAtAsc(UUID runId);
}
