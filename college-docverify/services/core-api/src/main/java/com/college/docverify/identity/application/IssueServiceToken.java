package com.college.docverify.identity.application;

import com.college.docverify.audit.application.AuditRecorder;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.JwtTokenService;
import com.college.docverify.common.security.Role;
import org.springframework.stereotype.Service;

/**
 * POST /api/v1/service-tokens: an admin issues a token with role SERVICE for the AI service.
 * The token is shown once and is not stored. Put it in AI_SERVICE_TOKEN for both services.
 */
@Service
public class IssueServiceToken {

    private final JwtTokenService tokens;
    private final AuditRecorder audit;

    public IssueServiceToken(JwtTokenService tokens, AuditRecorder audit) {
        this.tokens = tokens;
        this.audit = audit;
    }

    public ServiceTokenView execute(CurrentUser me) {
        if (!me.is(Role.ADMIN)) {
            throw DocVerifyException.forbidden("Only an admin can issue a service token.");
        }
        ServiceTokenView view = ServiceTokenView.from(tokens.issueService());
        audit.record(me, "SERVICE_TOKEN_ISSUED", "SERVICE", me.id(),
                "expiresInSeconds=" + view.expiresInSeconds());
        return view;
    }
}
