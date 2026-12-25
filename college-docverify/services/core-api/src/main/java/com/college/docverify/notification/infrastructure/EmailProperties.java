package com.college.docverify.notification.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** docverify.notification.email: SMTP settings. Works with Amazon SES SMTP or any SMTP relay. */
@ConfigurationProperties(prefix = "docverify.notification.email")
public record EmailProperties(boolean enabled, String host, int port, String username, String password,
        String from, boolean starttls) {

    public EmailProperties {
        if (host == null || host.isBlank()) {
            host = "localhost";
        }
        if (port <= 0) {
            port = 25;
        }
        if (from == null || from.isBlank()) {
            from = "no-reply@college.example";
        }
    }
}
