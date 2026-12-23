package com.college.docverify.admission.infrastructure;

import com.college.docverify.admission.domain.AdmissionCategory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataAdmissionCategoryRepository extends JpaRepository<AdmissionCategory, UUID> {

    List<AdmissionCategory> findAllByActiveTrueOrderByNameAsc();
}
