package com.college.docverify.audit.api;

import com.college.docverify.audit.application.AuditEventView;
import com.college.docverify.audit.application.SearchAuditEvents;
import com.college.docverify.common.paging.PageParams;
import com.college.docverify.common.paging.PageResult;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-events")
public class AuditController {

    private final SearchAuditEvents searchAuditEvents;

    public AuditController(SearchAuditEvents searchAuditEvents) {
        this.searchAuditEvents = searchAuditEvents;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('AUDITOR','ADMIN')")
    public PageResult<AuditEventView> search(
            @RequestParam(required = false) UUID actorId,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(required = false) String action,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return searchAuditEvents.execute(actorId, entityType, entityId, action, PageParams.of(page, size));
    }
}
