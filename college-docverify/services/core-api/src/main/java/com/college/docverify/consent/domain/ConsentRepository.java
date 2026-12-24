package com.college.docverify.consent.domain;

import com.college.docverify.common.model.ConsentPurpose;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in consent.infrastructure. */
public interface ConsentRepository {

    Consent save(Consent consent);

    Optional<Consent> findById(UUID id);

    Optional<Consent> findActive(UUID userId, ConsentPurpose purpose);

    List<Consent> findByUser(UUID userId);
}