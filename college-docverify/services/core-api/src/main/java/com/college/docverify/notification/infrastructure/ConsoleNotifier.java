package com.college.docverify.notification.infrastructure;

import com.college.docverify.notification.domain.NotificationMessage;
import com.college.docverify.notification.domain.Notifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Development and test only: prints the message to the log so you can read the OTP.
 * There is deliberately no Notifier bean under the "prod" profile, so production will not start
 * (and will never log OTPs) until a real adapter exists.
 */
@Component
@Profile({"dev", "test"})
class ConsoleNotifier implements Notifier {

    private static final Logger log = LoggerFactory.getLogger(ConsoleNotifier.class);

    @Override
    public void send(NotificationMessage message) {
        log.info("[DEV NOTIFIER] {} to {} template={} params={}",
                message.channel(), message.to(), message.template(), message.params());
    }
}
