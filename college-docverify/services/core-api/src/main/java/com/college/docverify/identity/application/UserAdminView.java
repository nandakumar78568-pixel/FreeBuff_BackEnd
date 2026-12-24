package com.college.docverify.identity.application;

import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserStatus;
import java.time.Instant;
import java.util.UUID;

public record UserAdminView(UUID id, String name, String email, String mobile, Role role, UserStatus status,
        boolean totpEnabled, Instant createdAt) {

    static UserAdminView from(User u) {
        return new UserAdminView(u.getId(), u.getName(), u.getEmail(), u.getMobile(), u.getRole(), u.getStatus(),
                u.isTotpEnabled(), u.getCreatedAt());
    }
}