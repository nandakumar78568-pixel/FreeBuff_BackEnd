package com.college.docverify.admission.domain;

import com.college.docverify.common.paging.PageResult;
import java.util.Collection;
import java.util.List;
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

    /** Cases in the given statuses, oldest submission first. assigneeId null and unassignedOnly false means all. */
    List<Application> findQueue(Collection<ApplicationStatus> statuses, UUID assigneeId, boolean unassignedOnly);

    long countAll();

    /** Application count per status. */
    java.util.Map<ApplicationStatus, Long> countByStatus();

    /** Application count per admission category code (UG, PG, ...). */
    java.util.Map<String, Long> countByCategoryCode();
}
