package com.college.docverify.reporting.application;

import java.time.Instant;
import java.util.UUID;

/** The certificate code of an application, for the applicant and staff (not the masked public view). */
public record CertificateView(UUID applicationId, String code, Instant issuedAt, String publicPath) {
}
