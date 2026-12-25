package com.college.docverify.notification.infrastructure;

import com.college.docverify.notification.domain.EmailSender;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;

/** SMTP adapter (Amazon SES SMTP endpoint or any relay). Short timeouts, so a slow relay cannot hang the poller. */
class SmtpEmailSender implements EmailSender {

    private final JavaMailSenderImpl mail;
    private final String from;

    SmtpEmailSender(EmailProperties properties) {
        this.mail = new JavaMailSenderImpl();
        this.mail.setHost(properties.host());
        this.mail.setPort(properties.port());
        boolean auth = properties.username() != null && !properties.username().isBlank();
        if (auth) {
            this.mail.setUsername(properties.username());
            this.mail.setPassword(properties.password() == null ? "" : properties.password());
        }
        Properties javaMail = this.mail.getJavaMailProperties();
        javaMail.put("mail.smtp.auth", String.valueOf(auth));
        javaMail.put("mail.smtp.starttls.enable", String.valueOf(properties.starttls()));
        javaMail.put("mail.smtp.connectiontimeout", "5000");
        javaMail.put("mail.smtp.timeout", "5000");
        javaMail.put("mail.smtp.writetimeout", "5000");
        this.from = properties.from();
    }

    @Override
    public void send(String to, String template, Map<String, String> params) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subjectFor(template));
        message.setText(bodyFor(template, params));
        mail.send(message);
    }

    private static String subjectFor(String template) {
        return switch (template) {
            case "LOGIN_OTP" -> "Your login code";
            case "APPLICATION_SUBMITTED" -> "Your application was received";
            case "CORRECTION_REQUESTED" -> "Action needed: correction requested";
            case "APPLICATION_APPROVED" -> "Your application was approved";
            case "APPLICATION_REJECTED" -> "Your application was not approved";
            default -> "Message from college admissions";
        };
    }

    private static String bodyFor(String template, Map<String, String> params) {
        String details = params.entrySet().stream()
                .map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining("\n"));
        return bodyText(template) + "\n\n" + details + "\n\nCollege Document Verification";
    }

    private static String bodyText(String template) {
        return switch (template) {
            case "LOGIN_OTP" -> "Use this code to log in. It expires in a few minutes.";
            case "APPLICATION_SUBMITTED" -> "We received your application. It is now being checked.";
            case "CORRECTION_REQUESTED" -> "The college asked for a correction. Please correct the documents and submit again before the deadline.";
            case "APPLICATION_APPROVED" -> "Your application was approved.";
            case "APPLICATION_REJECTED" -> "Your application was rejected. The reason is below.";
            default -> "You have a new message.";
        };
    }
}
