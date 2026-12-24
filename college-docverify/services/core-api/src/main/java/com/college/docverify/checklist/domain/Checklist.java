package com.college.docverify.checklist.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One version of the required-documents list for an admission category. Versions are never edited, only replaced. */
@Entity
@Table(name = "checklists")
public class Checklist {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID categoryId;

    @Column(nullable = false, updatable = false)
    private int versionNo;

    @Column(nullable = false, updatable = false)
    private LocalDate effectiveFrom;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "checklist_id", nullable = false, updatable = false)
    @OrderBy("sortOrder ASC")
    private List<ChecklistItem> items = new ArrayList<>();

    protected Checklist() {
    }

    public static Checklist publish(UUID categoryId, int versionNo, LocalDate effectiveFrom,
            List<ChecklistItem> items, Instant now) {
        Checklist checklist = new Checklist();
        checklist.categoryId = categoryId;
        checklist.versionNo = versionNo;
        checklist.effectiveFrom = effectiveFrom;
        checklist.active = true;
        checklist.createdAt = now;
        checklist.items.addAll(items);
        return checklist;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public int getVersionNo() {
        return versionNo;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public boolean isActive() {
        return active;
    }

    public List<ChecklistItem> getItems() {
        return items;
    }
}