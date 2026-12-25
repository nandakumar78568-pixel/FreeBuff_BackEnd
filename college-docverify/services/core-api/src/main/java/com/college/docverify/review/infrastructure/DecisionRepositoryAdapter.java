package com.college.docverify.review.infrastructure;

import com.college.docverify.review.domain.Decision;
import com.college.docverify.review.domain.DecisionRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class DecisionRepositoryAdapter implements DecisionRepository {

    private final SpringDataDecisionRepository jpa;

    DecisionRepositoryAdapter(SpringDataDecisionRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Decision save(Decision decision) {
        return jpa.saveAndFlush(decision);
    }

    @Override
    public List<Decision> findByApplication(UUID applicationId) {
        return jpa.findAllByApplicationIdOrderByDecidedAtDesc(applicationId);
    }
}
