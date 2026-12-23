package com.college.docverify.common.security;

import com.college.docverify.common.error.DocVerifyException;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/** Who is calling, read from the access token. */
public record CurrentUser(UUID id, Role role) {

    public static CurrentUser from(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null || roles.isEmpty() || jwt.getSubject() == null) {
            throw DocVerifyException.unauthorized("invalid-token", "Invalid token", "The access token has no user or role.");
        }
        try {
            return new CurrentUser(UUID.fromString(jwt.getSubject()), Role.valueOf(roles.get(0)));
        } catch (IllegalArgumentException e) {
            throw DocVerifyException.unauthorized("invalid-token", "Invalid token", "The access token is malformed.");
        }
    }

    public boolean is(Role expected) {
        return role == expected;
    }
}
