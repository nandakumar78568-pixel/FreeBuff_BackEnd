package com.college.docverify.consent.application;

import com.college.docverify.common.model.ConsentPurpose;
import com.college.docverify.consent.domain.Consent;
import java.time.Instant;
import java.util.UUID;

public record ConsentView(UUID id, ConsentPurpose purpose, String noticeVersion, Instant grantedAt,
        Instant withdrawnAt, boolean active) {

    static ConsentView from(Consent c) {
        return new ConsentView(c.getId(), c.getPurpose(), c.getNoticeVersion(), c.getGrantedAt(),
                c.getWithdrawnAt(), c.isActive());
    }
}