package com.college.docverify.verification.infrastructure;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Production must use a strong QR signing secret; other secrets are checked by their own beans. */
@Component
@Profile("prod")
class ProductionSecretsCheck implements InitializingBean {

    private static final int MIN_LENGTH = 32;

    private final VerificationProperties properties;

    ProductionSecretsCheck(VerificationProperties properties) {
        this.properties = properties;
    }

    @Override
    public void afterPropertiesSet() {
        String secret = properties.qr().secret();
        if (secret == null || secret.length() < MIN_LENGTH) {
            throw new IllegalStateException("docverify.verification.qr.secret (env QR_SECRET) must be at least "
                    + MIN_LENGTH + " characters long in production");
        }
    }
}
