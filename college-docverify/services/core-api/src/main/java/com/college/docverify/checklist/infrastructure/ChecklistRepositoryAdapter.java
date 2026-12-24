package com.college.docverify.checklist.infrastructure;

import com.college.docverify.checklist.domain.Checklist;
import com.college.docverify.checklist.domain.ChecklistRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class ChecklistRepositoryAdapter implements ChecklistRepository {

    private final SpringDataChecklistRepository jpa;

    ChecklistRepositoryAdapter(SpringDataChecklistRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Checklist save(Checklist checklist) {
        return jpa.saveAndFlush(checklist);
    }

    @Override
    public Optional<Checklist> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<Checklist> findActiveByCategory(UUID categoryId) {
        return jpa.findFirstByCategoryIdAndActiveTrueOrderByVersionNoDesc(categoryId);
    }

    @Override
    public int maxVersionNo(UUID categoryId) {
        return jpa.maxVersionNo(categoryId);
    }

    @Override
    public void deactivateAll(UUID categoryId) {
        jpa.deactivateAll(categoryId);
    }
}