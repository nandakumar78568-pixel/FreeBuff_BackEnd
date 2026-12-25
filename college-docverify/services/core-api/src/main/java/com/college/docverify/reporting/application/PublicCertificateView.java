package com.college.docverify.reporting.application;

import java.time.Instant;

/** Public answer for GET /api/v1/public/certificates/{code}. It shows no date of birth and only a masked name. */
public record PublicCertificateView(String code, String status, String categoryCode, Integer admissionYear,
        String holderName, Instant issuedAt) {
}
