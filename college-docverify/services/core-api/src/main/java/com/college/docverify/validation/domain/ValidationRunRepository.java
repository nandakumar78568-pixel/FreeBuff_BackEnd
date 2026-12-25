package com.college.docverify.validation.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in validation.infrastructure. */
public interface ValidationRunRepository {

    ValidationRun saveRun(ValidationRun run);

    Optional<ValidationRun> findRun(UUID id);

    Optional<ValidationRun> findLatestRun(UUID applicationId);

    List<ValidationResult> saveResults(List<ValidationResult> results);

    List<ValidationResult> findResults(UUID runId);
}
