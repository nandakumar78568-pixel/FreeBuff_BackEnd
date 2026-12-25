package com.college.docverify.review.domain;

import java.util.List;
import java.util.UUID;

/** Port. Implemented in review.infrastructure. */
public interface DecisionRepository {

    Decision save(Decision decision);

    /** Newest decision first. */
    List<Decision> findByApplication(UUID applicationId);
}
