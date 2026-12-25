package com.college.docverify.notification.domain;

import java.util.Map;

/** Port for SMS. The adapter (an SMS gateway, with DLT templates in India) is chosen in infrastructure. */
public interface SmsSender {

    void send(String to, String template, Map<String, String> params);
}
