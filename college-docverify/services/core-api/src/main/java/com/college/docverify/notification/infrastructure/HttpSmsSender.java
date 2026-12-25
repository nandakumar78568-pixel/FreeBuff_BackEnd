package com.college.docverify.notification.infrastructure;

import com.college.docverify.notification.domain.SmsSender;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * HTTP SMS gateway adapter. It posts JSON {sender, to, template, params} to the gateway URL
 * with an optional bearer key. The gateway (with the DLT-approved template names) maps the
 * template name to the approved SMS text.
 */
class HttpSmsSender implements SmsSender {

    private final SmsProperties properties;
    private final RestClient client;

    HttpSmsSender(SmsProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);
        RestClient.Builder builder = RestClient.builder().requestFactory(factory).baseUrl(properties.gatewayUrl());
        if (properties.apiKey() != null && !properties.apiKey().isBlank()) {
            builder.defaultHeader("Authorization", "Bearer " + properties.apiKey());
        }
        this.client = builder.build();
    }

    @Override
    public void send(String to, String template, Map<String, String> params) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sender", properties.sender());
        body.put("to", to);
        body.put("template", template);
        body.put("params", params);
        client.post()
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }
}
