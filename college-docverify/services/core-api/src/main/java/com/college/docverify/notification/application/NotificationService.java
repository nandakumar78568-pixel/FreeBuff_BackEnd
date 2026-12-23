package com.college.docverify.notification.application;

import com.college.docverify.notification.domain.Channel;
import com.college.docverify.notification.domain.NotificationMessage;
import com.college.docverify.notification.domain.Notifier;
import java.util.Map;
import org.springframework.stereotype.Service;

/** What other modules call. They never see the Notifier adapters. */
@Service
public class NotificationService {

    private final Notifier notifier;

    public NotificationService(Notifier notifier) {
        this.notifier = notifier;
    }

    public void sendLoginOtp(String to, boolean isEmail, String code, int validMinutes) {
        notifier.send(new NotificationMessage(
                isEmail ? Channel.EMAIL : Channel.SMS,
                to,
                "LOGIN_OTP",
                Map.of("code", code, "validMinutes", String.valueOf(validMinutes))));
    }
}
