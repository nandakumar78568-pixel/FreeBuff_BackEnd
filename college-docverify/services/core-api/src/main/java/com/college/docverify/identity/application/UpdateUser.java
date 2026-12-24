package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.RefreshTokenRepository;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import com.college.docverify.identity.domain.UserStatus;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** PATCH /users/{id}: rename, change a staff role, enable or disable. Null means "leave as it is". */
@Service
public class UpdateUser {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final AuditRecorder audit;
    private final Clock clock;

    public UpdateUser(UserRepository users, RefreshTokenRepository refreshTokens, AuditRecorder audit, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public UserAdminView execute(CurrentUser me, UUID id, String name, Role role, UserStatus status) {
        AdminOnly.require(me);
        User user = users.findById(id).orElseThrow(() -> DocVerifyException.notFound("User not found."));
        if (user.getId().equals(me.id()) && (role != null || status != null)) {
            throw DocVerifyException.conflict("cannot-change-self", "Not allowed on your own account",
                    "Ask another admin to change your role or status.");
        }

        List<String> changed = new ArrayList<>();
        boolean closeSessions = false;
        if (name != null) {
            user.rename(name.trim());
            changed.add("name");
        }
        if (role != null && role != user.getRole()) {
            if (!user.getRole().isStaff() || !role.isStaff()) {
                throw DocVerifyException.businessRule("invalid-role-change", "Invalid role change",
                        "Only staff accounts can change to another staff role.");
            }
            user.changeRole(role);
            changed.add("role");
            closeSessions = true;
        }
        if (status != null && status != user.getStatus()) {
            if (status == UserStatus.DISABLED) {
                user.disable();
                closeSessions = true;
            } else {
                user.enable();
            }
            changed.add("status");
        }
        users.save(user);
        if (closeSessions) {
            refreshTokens.revokeAllForUser(user.getId(), clock.instant());
        }
        audit.record(me, "USER_UPDATED", "USER", user.getId(), "fields=" + String.join(",", changed));
        return UserAdminView.from(user);
    }
}