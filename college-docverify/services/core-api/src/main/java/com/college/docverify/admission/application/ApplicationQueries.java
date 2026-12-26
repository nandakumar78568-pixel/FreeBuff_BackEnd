package com.college.docverify.admission.application;

import com.college.docverify.admission.domain.AdmissionCategoryRepository;
import com.college.docverify.admission.domain.ApplicationRepository;
import com.college.docverify.admission.domain.ApplicationSearch;
import com.college.docverify.admission.domain.ApplicationStatus;
import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.paging.PageParams;
import com.college.docverify.common.paging.PageResult;
import com.college.docverify.common.security.CurrentUser;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The read side: get one application, list applications, list categories. */
@Service
@Transactional(readOnly = true)
public class ApplicationQueries {

    /** API sort names -> entity attribute names. Anything else is rejected, so clients cannot sort by arbitrary columns. */
    private static final Map<String, String> SORTABLE = Map.of(
            "createdAt", "createdAt",
            "updatedAt", "updatedAt",
            "submittedAt", "submittedAt",
            "status", "status",
            "year", "admissionYear");

    private final ApplicationRepository applications;
    private final AdmissionCategoryRepository categories;

    public ApplicationQueries(ApplicationRepository applications, AdmissionCategoryRepository categories) {
        this.applications = applications;
        this.categories = categories;
    }

    public ApplicationView get(CurrentUser me, UUID id) {
        return ApplicationView.from(ApplicationAccess.loadReadable(applications, me, id));
    }

    /** System use only (background validation after an AI result). No user check. */
    public ApplicationView applicationForSystem(UUID id) {
        return ApplicationView.from(applications.findById(id)
                .orElseThrow(() -> DocVerifyException.notFound("Application not found.")));
    }

    public PageResult<ApplicationView> search(CurrentUser me, ApplicationStatus status, UUID categoryId,
            Integer year, String sort, PageParams page) {
        UUID applicantFilter;
        switch (me.role()) {
            case APPLICANT -> applicantFilter = me.id();          // applicants only ever see their own
            case VERIFIER, ADMISSION_OFFICER -> applicantFilter = null;
            default -> throw DocVerifyException.forbidden("Your role cannot list applications.");
        }

        String[] parts = (sort == null || sort.isBlank() ? "createdAt,desc" : sort).split(",");
        String attribute = SORTABLE.get(parts[0].trim());
        boolean descending = parts.length > 1 && parts[1].trim().equalsIgnoreCase("desc");
        if (attribute == null || (parts.length > 1 && !descending && !parts[1].trim().equalsIgnoreCase("asc"))) {
            throw DocVerifyException.badRequest("invalid-sort", "Invalid sort",
                    "Use sort=<field>,<asc|desc> with one of " + SORTABLE.keySet() + ".");
        }

        ApplicationSearch criteria = new ApplicationSearch(applicantFilter, status, categoryId, year, attribute, descending);
        return applications.search(criteria, page.page(), page.size()).map(ApplicationView::from);
    }

    public List<CategoryView> categories() {
        return categories.findAllActive().stream().map(CategoryView::from).toList();
    }

    /** Counts for the dashboard: total, per status and per category code. */
    public ApplicationStats stats() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ApplicationStatus status : ApplicationStatus.values()) {
            byStatus.put(status.name(), 0L);
        }
        applications.countByStatus().forEach((status, count) -> byStatus.put(status.name(), count));
        Map<String, Long> byCategory = new TreeMap<>(applications.countByCategoryCode());
        return new ApplicationStats(applications.countAll(), byStatus, byCategory);
    }
}
