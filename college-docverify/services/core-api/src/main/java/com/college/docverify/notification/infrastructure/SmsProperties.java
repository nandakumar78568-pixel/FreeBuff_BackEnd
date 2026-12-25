package com.college.docverify.notification.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** docverify.notification.sms: HTTP SMS gateway settings (DLT templates in India). */
@ConfigurationProperties(prefix = "docverify.notification.sms")
public record SmsProperties(String gatewayUrl, String apiKey, String sender) {

    public SmsProperties {
        if (sender == null || sender.isBlank()) {
            sender = "COLLEGE";
        }
    }
}
