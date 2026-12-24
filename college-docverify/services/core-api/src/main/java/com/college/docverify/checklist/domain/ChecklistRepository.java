package com.college.docverify.checklist.domain;

import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in checklist.infrastructure. */
public interface ChecklistRepository {

    Checklist save(Checklist checklist);

    Optional<Checklist> findById(UUID id);

    Optional<Checklist> findActiveByCategory(UUID categoryId);

    /** 0 when the category has no checklist yet. */
    int maxVersionNo(UUID categoryId);

    void deactivateAll(UUID categoryId);
}