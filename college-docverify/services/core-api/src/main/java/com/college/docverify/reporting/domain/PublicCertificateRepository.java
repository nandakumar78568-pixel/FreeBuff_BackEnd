package com.college.docverify.reporting.domain;

import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in reporting.infrastructure. */
public interface PublicCertificateRepository {

    PublicCertificate save(PublicCertificate certificate);

    Optional<PublicCertificate> findByCode(String code);

    Optional<PublicCertificate> findByApplication(UUID applicationId);
}
