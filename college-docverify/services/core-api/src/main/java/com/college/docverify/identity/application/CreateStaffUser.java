package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.PasswordPolicy;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.time.Clock;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POST /users. The admin sets a first password; the new staff member changes it and sets up the authenticator app. */
@Service
public class CreateStaffUser {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuditRecorder audit;
    private final Clock clock;

    public CreateStaffUser(UserRepository users, PasswordEncoder passwordEncoder, AuditRecorder audit, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public UserAdminView execute(CurrentUser me, String name, String email, Role role, String password) {
        AdminOnly.require(me);
        if (!role.isStaff()) {
            throw DocVerifyException.badRequest("invalid-role", "Invalid role",
                    "Staff accounts are VERIFIER, ADMISSION_OFFICER, ADMIN or AUDITOR.");
        }
        String normalised = email.trim().toLowerCase(Locale.ROOT);
        if (users.findByEmail(normalised).isPresent()) {
            throw DocVerifyException.conflict("user-exists", "User already exists",
                    "An account with this email already exists.");
        }
        PasswordPolicy.check(password);
        User saved = users.save(User.staff(name.trim(), normalised, role, passwordEncoder.encode(password), clock.instant()));
        audit.record(me, "USER_CREATED", "USER", saved.getId(), "role=" + role);
        return UserAdminView.from(saved);
    }
}