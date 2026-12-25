package com.college.docverify.verification.domain;

import com.college.docverify.common.paging.PageResult;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in verification.infrastructure. */
public interface VerificationRequestRepository {

    VerificationRequest save(VerificationRequest request);

    Optional<VerificationRequest> findById(UUID id);

    /** Oldest request first. status null means every status. */
    PageResult<VerificationRequest> search(VerificationStatus status, int page, int size);

    /** Request count per status name, for the dashboard. */
    Map<String, Long> countByStatus();
}
