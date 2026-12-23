package com.college.docverify.admission.infrastructure;

import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationStatus;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringDataApplicationRepository
        extends JpaRepository<Application, UUID>, JpaSpecificationExecutor<Application> {

    boolean existsByApplicantIdAndCategoryIdAndAdmissionYearAndStatusNot(
            UUID applicantId, UUID categoryId, int admissionYear, ApplicationStatus status);
}
