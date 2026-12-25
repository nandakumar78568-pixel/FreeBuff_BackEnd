package com.college.docverify.identity.application;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What other modules may ask about a user: contact details and staff role. Never the password or TOTP secret. */
@Service
@Transactional(readOnly = true)
public class UserDirectory {

    public record UserContact(UUID id, String name, Role role, String email, String mobile, boolean active) {

        static UserContact from(User u) {
            return new UserContact(u.getId(), u.getName(), u.getRole(), u.getEmail(), u.getMobile(), u.isActive());
        }
    }

    private final UserRepository users;

    public UserDirectory(UserRepository users) {
        this.users = users;
    }

    public UserContact contact(UUID userId) {
        return users.findById(userId)
                .map(UserContact::from)
                .orElseThrow(() -> DocVerifyException.notFound("User not found."));
    }

    /** A reviewer must be an active VERIFIER or ADMISSION_OFFICER. */
    public UserContact requireReviewer(UUID userId) {
        UserContact user = contact(userId);
        if (!user.active() || (user.role() != Role.VERIFIER && user.role() != Role.ADMISSION_OFFICER)) {
            throw DocVerifyException.businessRule("invalid-reviewer", "Invalid reviewer",
                    "Assign the case to an active verifier or admission officer.");
        }
        return user;
    }
}
