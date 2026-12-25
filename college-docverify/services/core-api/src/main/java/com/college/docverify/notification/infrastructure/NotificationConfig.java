package com.college.docverify.notification.infrastructure;

import com.college.docverify.notification.domain.EmailSender;
import com.college.docverify.notification.domain.SmsSender;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/**
 * Chooses the adapters from configuration. Without SMTP or SMS gateway settings the service
 * logs messages instead, which is fine in dev and test. The prod profile refuses to start
 * without real adapters, so production never writes OTPs or notices only to a log.
 */
@Configuration
@EnableConfigurationProperties({EmailProperties.class, SmsProperties.class})
class NotificationConfig {

    @Bean
    EmailSender emailSender(EmailProperties properties, Environment environment) {
        if (properties.enabled()) {
            return new SmtpEmailSender(properties);
        }
        requireNotProd(environment, "docverify.notification.email.enabled", "SMTP email settings");
        return new ConsoleEmailSender();
    }

    @Bean
    SmsSender smsSender(SmsProperties properties, Environment environment) {
        if (properties.gatewayUrl() != null && !properties.gatewayUrl().isBlank()) {
            return new HttpSmsSender(properties);
        }
        requireNotProd(environment, "docverify.notification.sms.gateway-url", "SMS gateway settings");
        return new ConsoleSmsSender();
    }

    private static void requireNotProd(Environment environment, String property, String what) {
        if (environment.acceptsProfiles(Profiles.of("prod"))) {
            throw new IllegalStateException("Set " + property + " (" + what
                    + ") before running the prod profile; the console adapter is not allowed in production.");
        }
    }
}
