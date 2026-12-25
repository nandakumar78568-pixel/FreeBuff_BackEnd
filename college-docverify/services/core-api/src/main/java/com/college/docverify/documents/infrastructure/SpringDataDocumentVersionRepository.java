package com.college.docverify.documents.infrastructure;

import com.college.docverify.documents.domain.DocumentVersion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataDocumentVersionRepository extends JpaRepository<DocumentVersion, UUID> {

    List<DocumentVersion> findAllByDocumentIdOrderByVersionNoAsc(UUID documentId);

    Optional<DocumentVersion> findByDocumentIdAndVersionNo(UUID documentId, int versionNo);

    void deleteByDocumentId(UUID documentId);

    @Query("select count(v) > 0 from DocumentVersion v, Document d "
            + "where v.documentId = d.id and v.sha256 = :sha256 and d.applicationId <> :applicationId")
    boolean existsShaInOtherApplication(@Param("sha256") String sha256,
            @Param("applicationId") UUID applicationId);
}
