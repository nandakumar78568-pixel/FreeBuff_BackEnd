package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.IssuedToken;
import com.college.docverify.common.security.JwtTokenService;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * POST /auth/session for staff: email plus password.
 * TODO (next slice): TOTP second factor, which the architecture document requires for staff.
 */
@Service
public class LoginWithPassword {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokens;
    private final AuditRecorder audit;
    private final String dummyHash;

    public LoginWithPassword(UserRepository users, PasswordEncoder passwordEncoder, JwtTokenService tokens,
            AuditRecorder audit) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.audit = audit;
        this.dummyHash = passwordEncoder.encode("not-a-real-password");   // equalises timing for unknown emails
    }

    @Transactional(noRollbackFor = DocVerifyException.class)
    public IssuedToken execute(String email, String password) {
        String normalised = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        Optional<User> found = normalised.isEmpty() ? Optional.empty() : users.findByEmail(normalised);

        String hash = found.map(User::getPasswordHash).orElse(dummyHash);
        boolean passwordOk = password != null && hash != null && passwordEncoder.matches(password, hash);

        User user = found.orElse(null);
        if (user == null || !passwordOk || !user.isActive() || user.getRole() == Role.APPLICANT) {
            audit.record(null, "LOGIN_FAILED", "USER", user == null ? null : user.getId(), "method=password");
            throw DocVerifyException.unauthorized("invalid-credentials", "Invalid credentials",
                    "The email or password is wrong.");
        }

        audit.record(new CurrentUser(user.getId(), user.getRole()), "LOGIN_SUCCEEDED", "USER", user.getId(),
                "method=password");
        return tokens.issue(user.getId(), user.getRole());
    }
}
