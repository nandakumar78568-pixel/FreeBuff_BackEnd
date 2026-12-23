package com.college.docverify.admission.domain;

import com.college.docverify.common.paging.PageResult;
import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in admission.infrastructure. */
public interface ApplicationRepository {

    /** Saves and flushes, so the returned entity already has its new version. */
    Application save(Application application);

    Optional<Application> findById(UUID id);

    /** True if the applicant already has a live (not withdrawn) application for this category and year. */
    boolean existsLive(UUID applicantId, UUID categoryId, int year);

    PageResult<Application> search(ApplicationSearch search, int page, int size);
}
