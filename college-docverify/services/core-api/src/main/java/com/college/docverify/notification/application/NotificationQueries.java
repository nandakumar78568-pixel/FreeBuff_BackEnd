package com.college.docverify.notification.application;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.notification.domain.NotificationRecordRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** GET /notifications: admin and auditor can see what was sent to applicants. */
@Service
public class NotificationQueries {

    private final NotificationRecordRepository records;

    public NotificationQueries(NotificationRecordRepository records) {
        this.records = records;
    }

    @Transactional(readOnly = true)
    public List<NotificationView> recent(CurrentUser me) {
        if (!me.is(Role.ADMIN) && !me.is(Role.AUDITOR)) {
            throw DocVerifyException.forbidden("Only an admin or auditor can read notifications.");
        }
        return records.findRecent(100).stream().map(NotificationView::from).toList();
    }
}
