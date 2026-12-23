package com.college.docverify.admission.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in admission.infrastructure. */
public interface AdmissionCategoryRepository {

    Optional<AdmissionCategory> findById(UUID id);

    List<AdmissionCategory> findAllActive();
}
