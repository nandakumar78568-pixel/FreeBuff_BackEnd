package com.college.docverify.verification.infrastructure;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ProductionSecretsCheckTest {

    private static ProductionSecretsCheck check(String qrSecret) {
        VerificationProperties properties = new VerificationProperties(null, new VerificationProperties.Qr(qrSecret), null, null);
        return new ProductionSecretsCheck(properties);
    }

    @Test
    void acceptsAStrongQrSecret() {
        assertThatCode(() -> check("0123456789abcdef0123456789abcdef").afterPropertiesSet())
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsMissingOrShortQrSecret() {
        assertThatThrownBy(() -> check("").afterPropertiesSet()).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> check("short").afterPropertiesSet()).isInstanceOf(IllegalStateException.class);
    }
}
