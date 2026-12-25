package com.college.docverify.common.security;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "docverify.security")
public record SecurityProperties(String jwtSecret, Duration accessTokenTtl, Duration refreshTokenTtl,
        Duration serviceTokenTtl, boolean requireStaffTotp, List<String> allowedOrigins) {

    public SecurityProperties {
        if (accessTokenTtl == null) {
            accessTokenTtl = Duration.ofMinutes(15);
        }
        if (refreshTokenTtl == null) {
            refreshTokenTtl = Duration.ofDays(7);
        }
        if (serviceTokenTtl == null) {
            serviceTokenTtl = Duration.ofDays(30);
        }
        if (allowedOrigins == null) {
            allowedOrigins = List.of();
        }
    }
}