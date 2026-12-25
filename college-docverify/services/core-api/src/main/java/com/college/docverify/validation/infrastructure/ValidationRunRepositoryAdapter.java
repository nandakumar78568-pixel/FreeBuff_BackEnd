package com.college.docverify.validation.infrastructure;

import com.college.docverify.validation.domain.ValidationResult;
import com.college.docverify.validation.domain.ValidationRun;
import com.college.docverify.validation.domain.ValidationRunRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class ValidationRunRepositoryAdapter implements ValidationRunRepository {

    private final SpringDataValidationRunRepository runs;
    private final SpringDataValidationResultRepository results;

    ValidationRunRepositoryAdapter(SpringDataValidationRunRepository runs,
            SpringDataValidationResultRepository results) {
        this.runs = runs;
        this.results = results;
    }

    @Override
    public ValidationRun saveRun(ValidationRun run) {
        return runs.saveAndFlush(run);
    }

    @Override
    public Optional<ValidationRun> findRun(UUID id) {
        return runs.findById(id);
    }

    @Override
    public Optional<ValidationRun> findLatestRun(UUID applicationId) {
        return runs.findFirstByApplicationIdOrderByStartedAtDesc(applicationId);
    }

    @Override
    public List<ValidationResult> saveResults(List<ValidationResult> rows) {
        return results.saveAllAndFlush(rows);
    }

    @Override
    public List<ValidationResult> findResults(UUID runId) {
        return results.findAllByRunIdOrderByCreatedAtAsc(runId);
    }
}
