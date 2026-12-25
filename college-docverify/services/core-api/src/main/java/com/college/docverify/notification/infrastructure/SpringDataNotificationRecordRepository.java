package com.college.docverify.notification.infrastructure;

import com.college.docverify.notification.domain.NotificationRecord;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataNotificationRecordRepository extends JpaRepository<NotificationRecord, UUID> {

    List<NotificationRecord> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
