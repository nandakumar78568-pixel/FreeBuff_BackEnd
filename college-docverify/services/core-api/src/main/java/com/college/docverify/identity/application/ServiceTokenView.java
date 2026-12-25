package com.college.docverify.identity.application;

/** A newly issued service token for the AI service. Treat it like a password. */
public record ServiceTokenView(String token, long expiresInSeconds) {

    public static ServiceTokenView from(com.college.docverify.common.security.IssuedToken issued) {
        return new ServiceTokenView(issued.accessToken(), issued.expiresInSeconds());
    }
}
