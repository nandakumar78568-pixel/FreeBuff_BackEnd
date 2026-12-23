package com.college.docverify.audit.application;

import com.college.docverify.audit.domain.AuditEvent;
import com.college.docverify.audit.domain.AuditEventRepository;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.web.RequestInfo;
import com.college.docverify.common.web.TraceIdFilter;
import java.time.Clock;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The only way other modules write to the audit trail. It joins the caller's transaction, so an action
 * and its audit row commit (or roll back) together.
 */
@Service
public class AuditRecorder {

    private static final int MAX_DETAILS = 2000;

    private final AuditEventRepository events;
    private final Clock clock;

    public AuditRecorder(AuditEventRepository events, Clock clock) {
        this.events = events;
        this.clock = clock;
    }

    /** actor may be null when nobody is logged in yet (for example a failed login). Keep personal data out of details. */
    @Transactional
    public void record(CurrentUser actor, String action, String entityType, UUID entityId, String details) {
        String safeDetails = details != null && details.length() > MAX_DETAILS ? details.substring(0, MAX_DETAILS) : details;
        events.save(new AuditEvent(
                actor == null ? null : actor.id(),
                actor == null ? null : actor.role().name(),
                action, entityType, entityId, safeDetails,
                RequestInfo.clientIp(), MDC.get(TraceIdFilter.MDC_KEY), clock.instant()));
    }
}
