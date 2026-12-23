package com.college.docverify.common.security;

public record IssuedToken(String accessToken, long expiresInSeconds) {
}
