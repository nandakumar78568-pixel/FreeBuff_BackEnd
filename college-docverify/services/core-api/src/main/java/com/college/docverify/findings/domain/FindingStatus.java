package com.college.docverify.findings.domain;

/** A finding starts OPEN and a reviewer confirms or dismisses it. It is never deleted. */
public enum FindingStatus {
    OPEN,
    CONFIRMED,
    DISMISSED
}
