package com.college.docverify.checklist.infrastructure;

import com.college.docverify.checklist.domain.Checklist;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataChecklistRepository extends JpaRepository<Checklist, UUID> {

    Optional<Checklist> findFirstByCategoryIdAndActiveTrueOrderByVersionNoDesc(UUID categoryId);

    @Query("select coalesce(max(c.versionNo), 0) from Checklist c where c.categoryId = :categoryId")
    int maxVersionNo(@Param("categoryId") UUID categoryId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Checklist c set c.active = false where c.categoryId = :categoryId and c.active = true")
    void deactivateAll(@Param("categoryId") UUID categoryId);
}