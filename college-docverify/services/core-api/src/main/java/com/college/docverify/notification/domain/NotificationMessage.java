package com.college.docverify.notification.domain;

import java.util.Map;

public record NotificationMessage(Channel channel, String to, String template, Map<String, String> params) {
}
