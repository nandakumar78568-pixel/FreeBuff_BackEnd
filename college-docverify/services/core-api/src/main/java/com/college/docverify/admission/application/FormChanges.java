package com.college.docverify.admission.application;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The fields a PATCH wants to change; null means "leave as it is". */
public record FormChanges(String applicantName, LocalDate dateOfBirth, String parentName) {

    /** Field names only, never values: personal data stays out of the audit trail. */
    String changedFieldNames() {
        List<String> names = new ArrayList<>();
        if (applicantName != null) {
            names.add("applicantName");
        }
        if (dateOfBirth != null) {
            names.add("dateOfBirth");
        }
        if (parentName != null) {
            names.add("parentName");
        }
        return String.join(",", names);
    }
}
