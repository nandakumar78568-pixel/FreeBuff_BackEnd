package com.college.docverify.admission.application;

import com.college.docverify.admission.domain.AdmissionCategory;
import java.util.UUID;

public record CategoryView(UUID id, String code, String name) {

    static CategoryView from(AdmissionCategory c) {
        return new CategoryView(c.getId(), c.getCode(), c.getName());
    }
}
