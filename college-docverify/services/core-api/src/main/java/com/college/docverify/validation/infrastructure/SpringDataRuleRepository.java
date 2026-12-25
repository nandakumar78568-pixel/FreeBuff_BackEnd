package com.college.docverify.validation.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataRuleRepository extends JpaRepository<RuleEntity, UUID> {

    List<RuleEntity> findAllByOrderByCodeAscVersionAsc();

    List<RuleEntity> findAllByActiveTrueOrderByCodeAsc();

    Optional<RuleEntity> findByCodeAndActiveTrue(String code);

    @Query("select coalesce(max(r.version), 0) from RuleEntity r where r.code = :code")
    int maxVersion(@Param("code") String code);

    List<RuleEntity> findAllByCodeAndActiveTrue(String code);
}
