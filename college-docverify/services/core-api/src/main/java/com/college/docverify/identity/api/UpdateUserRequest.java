package com.college.docverify.identity.api;

import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.UserStatus;
import jakarta.validation.constraints.Size;

/** Every field is optional: only the ones you send are changed. */
public record UpdateUserRequest(@Size(min = 1, max = 120) String name, Role role, UserStatus status) {
}