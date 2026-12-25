package com.college.docverify.reporting.infrastructure;

import com.college.docverify.reporting.domain.PublicCertificate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataPublicCertificateRepository extends JpaRepository<PublicCertificate, UUID> {

    Optional<PublicCertificate> findByCode(String code);

    Optional<PublicCertificate> findByApplicationId(UUID applicationId);
}
