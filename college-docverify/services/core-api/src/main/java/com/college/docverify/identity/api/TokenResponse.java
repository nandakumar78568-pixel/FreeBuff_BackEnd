package com.college.docverify.identity.api;

import com.college.docverify.common.security.IssuedToken;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {

    static TokenResponse from(IssuedToken token) {
        return new TokenResponse(token.accessToken(), "Bearer", token.expiresInSeconds());
    }
}
