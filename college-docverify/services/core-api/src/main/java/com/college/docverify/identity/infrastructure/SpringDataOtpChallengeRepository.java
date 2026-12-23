package com.college.docverify.identity.infrastructure;

import com.college.docverify.identity.domain.OtpChallenge;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataOtpChallengeRepository extends JpaRepository<OtpChallenge, UUID> {

    Optional<OtpChallenge> findFirstByIdentifierAndConsumedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(
            String identifier, Instant now);

    long countByIdentifierAndCreatedAtAfter(String identifier, Instant since);
}
