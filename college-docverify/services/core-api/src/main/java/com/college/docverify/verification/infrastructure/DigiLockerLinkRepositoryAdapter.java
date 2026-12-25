package com.college.docverify.verification.infrastructure;

import com.college.docverify.verification.domain.DigiLockerLink;
import com.college.docverify.verification.domain.DigiLockerLinkRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class DigiLockerLinkRepositoryAdapter implements DigiLockerLinkRepository {

    private final SpringDataDigiLockerLinkRepository jpa;

    DigiLockerLinkRepositoryAdapter(SpringDataDigiLockerLinkRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public DigiLockerLink save(DigiLockerLink link) {
        return jpa.saveAndFlush(link);
    }

    @Override
    public Optional<DigiLockerLink> findByState(String state) {
        return jpa.findByState(state);
    }

    @Override
    public Optional<DigiLockerLink> findLatestLinked(UUID userId) {
        return jpa.findFirstByUserIdAndStatusOrderByLinkedAtDesc(userId, DigiLockerLink.Status.LINKED);
    }
}
