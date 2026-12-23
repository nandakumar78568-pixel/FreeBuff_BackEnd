package com.college.docverify.common.security;

public enum Role {
    APPLICANT,
    VERIFIER,
    ADMISSION_OFFICER,
    ADMIN,
    AUDITOR,
    SERVICE;      // the AI service, using a service token

    public boolean isStaff() {
        return this == VERIFIER || this == ADMISSION_OFFICER || this == ADMIN || this == AUDITOR;
    }
}
