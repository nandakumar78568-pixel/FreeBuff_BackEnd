package com.college.docverify.notification.domain;

/** Port. Real adapters (Amazon SES, an SMS gateway with DLT registration) come later; each sits behind this interface. */
public interface Notifier {

    void send(NotificationMessage message);
}
