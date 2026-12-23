package com.college.docverify.audit.application;

import com.college.docverify.audit.domain.AuditEventRepository;
import com.college.docverify.audit.domain.AuditSearch;
import com.college.docverify.common.paging.PageParams;
import com.college.docverify.common.paging.PageResult;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SearchAuditEvents {

    private final AuditEventRepository events;

    public SearchAuditEvents(AuditEventRepository events) {
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResult<AuditEventView> execute(UUID actorId, String entityType, UUID entityId, String action,
            PageParams page) {
        return events.search(new AuditSearch(actorId, entityType, entityId, action), page.page(), page.size())
                .map(AuditEventView::from);
    }
}
