package com.college.docverify.admission.infrastructure;

import com.college.docverify.admission.domain.Application;
import com.college.docverify.admission.domain.ApplicationStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface SpringDataApplicationRepository
        extends JpaRepository<Application, UUID>, JpaSpecificationExecutor<Application> {

    boolean existsByApplicantIdAndCategoryIdAndAdmissionYearAndStatusNot(
            UUID applicantId, UUID categoryId, int admissionYear, ApplicationStatus status);

    @Query("select a.status, count(a) from Application a group by a.status")
    List<Object[]> groupByStatus();

    @Query("select c.code, count(a) from Application a join a.category c group by c.code")
    List<Object[]> groupByCategoryCode();
}
