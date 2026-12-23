package com.college.docverify.identity.application;

import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.User;
import java.util.UUID;

public record UserView(UUID id, String name, String email, String mobile, Role role) {

    static UserView from(User user) {
        return new UserView(user.getId(), user.getName(), user.getEmail(), user.getMobile(), user.getRole());
    }
}
