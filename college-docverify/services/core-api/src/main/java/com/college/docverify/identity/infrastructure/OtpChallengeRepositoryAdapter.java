package com.college.docverify.identity.infrastructure;

import com.college.docverify.identity.domain.OtpChallenge;
import com.college.docverify.identity.domain.OtpChallengeRepository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class OtpChallengeRepositoryAdapter implements OtpChallengeRepository {

    private final SpringDataOtpChallengeRepository jpa;

    OtpChallengeRepositoryAdapter(SpringDataOtpChallengeRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public OtpChallenge save(OtpChallenge challenge) {
        return jpa.save(challenge);
    }

    @Override
    public Optional<OtpChallenge> findLatestUnexpired(String identifier, Instant now) {
        return jpa.findFirstByIdentifierAndConsumedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(identifier, now);
    }

    @Override
    public long countIssuedSince(String identifier, Instant since) {
        return jpa.countByIdentifierAndCreatedAtAfter(identifier, since);
    }
}
