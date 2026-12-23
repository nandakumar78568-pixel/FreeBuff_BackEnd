package com.college.docverify.admission.infrastructure;

import com.college.docverify.admission.domain.AdmissionCategory;
import com.college.docverify.admission.domain.AdmissionCategoryRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class AdmissionCategoryRepositoryAdapter implements AdmissionCategoryRepository {

    private final SpringDataAdmissionCategoryRepository jpa;

    AdmissionCategoryRepositoryAdapter(SpringDataAdmissionCategoryRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<AdmissionCategory> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public List<AdmissionCategory> findAllActive() {
        return jpa.findAllByActiveTrueOrderByNameAsc();
    }
}
