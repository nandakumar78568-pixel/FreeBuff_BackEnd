package com.college.docverify.admission.domain;

import java.util.UUID;

/** Optional filters (null = any) plus sorting by an entity attribute name. */
public record ApplicationSearch(UUID applicantId, ApplicationStatus status, UUID categoryId, Integer year,
        String sortAttribute, boolean descending) {
}
