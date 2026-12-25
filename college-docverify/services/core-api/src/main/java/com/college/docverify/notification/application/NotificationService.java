package com.college.docverify.notification.application;

import com.college.docverify.notification.domain.Channel;
import com.college.docverify.notification.domain.EmailSender;
import com.college.docverify.notification.domain.NotificationRecord;
import com.college.docverify.notification.domain.NotificationRecordRepository;
import com.college.docverify.notification.domain.NotificationStatus;
import com.college.docverify.notification.domain.SmsSender;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/** What other modules and the outbox call. They never see the email or SMS adapters. */
@Service
public class NotificationService {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final EmailSender email;
    private final SmsSender sms;
    private final NotificationRecordRepository records;
    private final Clock clock;

    public NotificationService(EmailSender email, SmsSender sms, NotificationRecordRepository records, Clock clock) {
        this.email = email;
        this.sms = sms;
        this.records = records;
        this.clock = clock;
    }

    /** Login OTP goes straight out. It is not stored in the notifications table (no codes at rest). */
    public void sendLoginOtp(String to, boolean isEmail, String code, int validMinutes) {
        Map<String, String> params = Map.of("code", code, "validMinutes", String.valueOf(validMinutes));
        if (isEmail) {
            email.send(to, "LOGIN_OTP", params);
        } else {
            sms.send(to, "LOGIN_OTP", params);
        }
    }

    /**
     * Sends one notice and writes a notifications row for it. A failure is recorded and thrown,
     * so the outbox marks the event for a retry.
     */
    public void deliver(UUID outboxEventId, Channel channel, String to, String template,
            Map<String, String> params) {
        String payload = MAPPER.writeValueAsString(params);
        try {
            if (channel == Channel.EMAIL) {
                email.send(to, template, params);
            } else {
                sms.send(to, template, params);
            }
            records.save(NotificationRecord.of(outboxEventId, channel, template, to, NotificationStatus.SENT,
                    payload, null, clock.instant()));
        } catch (RuntimeException e) {
            records.save(NotificationRecord.of(outboxEventId, channel, template, to, NotificationStatus.FAILED,
                    payload, e.getMessage(), clock.instant()));
            throw e;
        }
    }
}
