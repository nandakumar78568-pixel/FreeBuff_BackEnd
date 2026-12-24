package com.college.docverify.identity.domain;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in identity.infrastructure. */
public interface RefreshTokenRepository {

    RefreshToken save(RefreshToken token);

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** Revokes every token that came from one login. */
    void revokeFamily(UUID familyId, Instant now);

    /** Ends all sessions of a user (password change, role change, account disabled). */
    void revokeAllForUser(UUID userId, Instant now);
}