package com.college.docverify.verification.infrastructure;

import com.college.docverify.verification.domain.DigiLockerLink;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataDigiLockerLinkRepository extends JpaRepository<DigiLockerLink, UUID> {

    Optional<DigiLockerLink> findByState(String state);

    Optional<DigiLockerLink> findFirstByUserIdAndStatusOrderByLinkedAtDesc(UUID userId, DigiLockerLink.Status status);
}
