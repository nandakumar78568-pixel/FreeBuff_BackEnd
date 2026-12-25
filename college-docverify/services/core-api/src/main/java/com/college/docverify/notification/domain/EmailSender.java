package com.college.docverify.notification.domain;

import java.util.Map;

/** Port for email. The adapter (SMTP / Amazon SES) is chosen in infrastructure from configuration. */
public interface EmailSender {

    void send(String to, String template, Map<String, String> params);
}
