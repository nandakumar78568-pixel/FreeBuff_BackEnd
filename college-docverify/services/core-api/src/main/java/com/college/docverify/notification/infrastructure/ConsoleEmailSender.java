package com.college.docverify.notification.infrastructure;

import com.college.docverify.notification.domain.EmailSender;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Development and test only: prints the message to the log so you can read the OTP. */
class ConsoleEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(ConsoleEmailSender.class);

    @Override
    public void send(String to, String template, Map<String, String> params) {
        log.info("[DEV NOTIFIER] EMAIL to {} template={} params={}", to, template, params);
    }
}
