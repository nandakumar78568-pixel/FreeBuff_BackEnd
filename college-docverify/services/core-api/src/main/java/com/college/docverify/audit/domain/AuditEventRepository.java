package com.college.docverify.audit.domain;

import com.college.docverify.common.paging.PageResult;

/** Port. Implemented in audit.infrastructure. */
public interface AuditEventRepository {

    AuditEvent save(AuditEvent event);

    PageResult<AuditEvent> search(AuditSearch search, int page, int size);
}
