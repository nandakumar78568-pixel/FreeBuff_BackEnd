package com.college.docverify.notification.infrastructure;

import com.college.docverify.notification.domain.SmsSender;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Development and test only: prints the message to the log. */
class ConsoleSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(ConsoleSmsSender.class);

    @Override
    public void send(String to, String template, Map<String, String> params) {
        log.info("[DEV NOTIFIER] SMS to {} template={} params={}", to, template, params);
    }
}
