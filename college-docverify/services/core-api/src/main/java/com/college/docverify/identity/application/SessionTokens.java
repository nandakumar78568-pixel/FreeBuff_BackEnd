package com.college.docverify.identity.application;

import com.college.docverify.common.security.JwtTokenService;
import com.college.docverify.common.security.SecurityProperties;
import com.college.docverify.identity.domain.RefreshToken;
import com.college.docverify.identity.domain.RefreshTokenRepository;
import com.college.docverify.identity.domain.User;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Creates the access token and the refresh token for a user. Shared by the login and renewal use cases. */
@Component
class SessionTokens {

    private final RefreshTokenRepository refreshTokens;
    private final JwtTokenService jwt;
    private final SecurityProperties properties;
    private final SecureRandom random = new SecureRandom();

    SessionTokens(RefreshTokenRepository refreshTokens, JwtTokenService jwt, SecurityProperties properties) {
        this.refreshTokens = refreshTokens;
        this.jwt = jwt;
        this.properties = properties;
    }

    /** A brand new login: starts a new token family. */
    Session open(User user, Instant now) {
        return issue(user, UUID.randomUUID(), now);
    }

    /** The next token of an existing family (used when renewing). */
    Session issue(User user, UUID familyId, Instant now) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(RefreshToken.issue(user.getId(), familyId, hash(raw), now, properties.refreshTokenTtl()));
        return new Session(jwt.issue(user.getId(), user.getRole()), raw, properties.refreshTokenTtl());
    }

    static String hash(String raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}