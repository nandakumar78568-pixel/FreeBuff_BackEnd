package com.college.docverify.consent.infrastructure;

import com.college.docverify.common.model.ConsentPurpose;
import com.college.docverify.consent.domain.Consent;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataConsentRepository extends JpaRepository<Consent, UUID> {

    Optional<Consent> findByUserIdAndPurposeAndWithdrawnAtIsNull(UUID userId, ConsentPurpose purpose);

    List<Consent> findAllByUserIdOrderByGrantedAtDesc(UUID userId);
}