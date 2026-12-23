package com.college.docverify.admission.infrastructure;

import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationRepository;
import com.college.docverify.admission.domain.ApplicationSearch;
import com.college.docverify.admission.domain.ApplicationStatus;
import com.college.docverify.common.paging.PageResult;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
class ApplicationRepositoryAdapter implements ApplicationRepository {

    private final SpringDataApplicationRepository jpa;

    ApplicationRepositoryAdapter(SpringDataApplicationRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Application save(Application application) {
        return jpa.saveAndFlush(application);
    }

    @Override
    public Optional<Application> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public boolean existsLive(UUID applicantId, UUID categoryId, int year) {
        return jpa.existsByApplicantIdAndCategoryIdAndAdmissionYearAndStatusNot(
                applicantId, categoryId, year, ApplicationStatus.WITHDRAWN);
    }

    @Override
    public PageResult<Application> search(ApplicationSearch search, int page, int size) {
        Specification<Application> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search.applicantId() != null) {
                predicates.add(cb.equal(root.get("applicantId"), search.applicantId()));
            }
            if (search.status() != null) {
                predicates.add(cb.equal(root.get("status"), search.status()));
            }
            if (search.categoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), search.categoryId()));
            }
            if (search.year() != null) {
                predicates.add(cb.equal(root.get("admissionYear"), search.year()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Sort sort = Sort.by(search.descending() ? Sort.Direction.DESC : Sort.Direction.ASC, search.sortAttribute());
        Page<Application> result = jpa.findAll(spec, PageRequest.of(page, size, sort));
        return new PageResult<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }
}
