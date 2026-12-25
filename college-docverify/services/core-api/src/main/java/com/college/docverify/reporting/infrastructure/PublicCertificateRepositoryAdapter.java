package com.college.docverify.reporting.infrastructure;

import com.college.docverify.reporting.domain.PublicCertificate;
import com.college.docverify.reporting.domain.PublicCertificateRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class PublicCertificateRepositoryAdapter implements PublicCertificateRepository {

    private final SpringDataPublicCertificateRepository jpa;

    PublicCertificateRepositoryAdapter(SpringDataPublicCertificateRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public PublicCertificate save(PublicCertificate certificate) {
        return jpa.saveAndFlush(certificate);
    }

    @Override
    public Optional<PublicCertificate> findByCode(String code) {
        return jpa.findByCode(code);
    }

    @Override
    public Optional<PublicCertificate> findByApplication(UUID applicationId) {
        return jpa.findByApplicationId(applicationId);
    }
}
