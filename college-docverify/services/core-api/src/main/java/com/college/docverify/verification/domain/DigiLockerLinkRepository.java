package com.college.docverify.verification.domain;

import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in verification.infrastructure. */
public interface DigiLockerLinkRepository {

    DigiLockerLink save(DigiLockerLink link);

    Optional<DigiLockerLink> findByState(String state);

    /** The newest LINKED row of this applicant, if any. */
    Optional<DigiLockerLink> findLatestLinked(UUID userId);
}
