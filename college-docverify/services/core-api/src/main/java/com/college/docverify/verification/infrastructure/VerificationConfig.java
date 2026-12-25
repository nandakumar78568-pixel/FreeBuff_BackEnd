package com.college.docverify.verification.infrastructure;

import com.college.docverify.verification.domain.CircuitStateStore;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(VerificationProperties.class)
class VerificationConfig {

    /** Redis when docverify.verification.circuit.redis-url (env CIRCUIT_REDIS_URL) is set; else local memory. */
    @Bean
    CircuitStateStore circuitStateStore(VerificationProperties properties, Clock clock,
            @Value("${docverify.verification.circuit.redis-url:}") String redisUrl) {
        if (redisUrl != null && !redisUrl.isBlank()) {
            return new RedisCircuitStateStore(properties, clock, redisUrl);
        }
        return new InMemoryCircuitStateStore(properties, clock);
    }
}
