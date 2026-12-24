package com.college.docverify.consent.infrastructure;

import com.college.docverify.common.model.ConsentPurpose;
import com.college.docverify.consent.domain.Consent;
import com.college.docverify.consent.domain.ConsentRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class ConsentRepositoryAdapter implements ConsentRepository {

    private final SpringDataConsentRepository jpa;

    ConsentRepositoryAdapter(SpringDataConsentRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Consent save(Consent consent) {
        return jpa.saveAndFlush(consent);
    }

    @Override
    public Optional<Consent> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<Consent> findActive(UUID userId, ConsentPurpose purpose) {
        return jpa.findByUserIdAndPurposeAndWithdrawnAtIsNull(userId, purpose);
    }

    @Override
    public List<Consent> findByUser(UUID userId) {
        return jpa.findAllByUserIdOrderByGrantedAtDesc(userId);
    }
}