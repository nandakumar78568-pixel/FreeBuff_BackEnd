package com.college.docverify.notification.domain;

import java.util.List;

/** Port. Implemented in notification.infrastructure. */
public interface NotificationRecordRepository {

    NotificationRecord save(NotificationRecord record);

    /** Newest first, at most limit rows. */
    List<NotificationRecord> findRecent(int limit);
}
