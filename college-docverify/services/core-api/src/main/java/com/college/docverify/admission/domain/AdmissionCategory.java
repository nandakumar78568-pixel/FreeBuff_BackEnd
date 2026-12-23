package com.college.docverify.admission.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** UG, PG, lateral entry, quota, scholarship. Each category gets its own document checklist (next slice). */
@Entity
@Table(name = "admission_categories")
public class AdmissionCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private boolean active;

    protected AdmissionCategory() {
    }

    public static AdmissionCategory of(String code, String name) {
        AdmissionCategory category = new AdmissionCategory();
        category.code = code;
        category.name = name;
        category.active = true;
        return category;
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }
}
