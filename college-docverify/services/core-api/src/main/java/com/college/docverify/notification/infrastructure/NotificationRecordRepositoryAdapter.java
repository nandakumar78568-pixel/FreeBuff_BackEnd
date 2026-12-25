package com.college.docverify.notification.infrastructure;

import com.college.docverify.notification.domain.NotificationRecord;
import com.college.docverify.notification.domain.NotificationRecordRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
class NotificationRecordRepositoryAdapter implements NotificationRecordRepository {

    private final SpringDataNotificationRecordRepository jpa;

    NotificationRecordRepositoryAdapter(SpringDataNotificationRecordRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public NotificationRecord save(NotificationRecord record) {
        return jpa.saveAndFlush(record);
    }

    @Override
    public List<NotificationRecord> findRecent(int limit) {
        return jpa.findAllByOrderByCreatedAtDesc(PageRequest.of(0, limit));
    }
}
