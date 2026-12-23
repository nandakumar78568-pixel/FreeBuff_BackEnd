package com.college.docverify.identity.domain;

import java.time.Instant;
import java.util.Optional;

/** Port. Implemented in identity.infrastructure. */
public interface OtpChallengeRepository {

    OtpChallenge save(OtpChallenge challenge);

    /** The newest code for this identifier that is not used and not expired yet. */
    Optional<OtpChallenge> findLatestUnexpired(String identifier, Instant now);

    long countIssuedSince(String identifier, Instant since);
}
