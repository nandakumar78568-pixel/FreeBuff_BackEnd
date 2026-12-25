package com.college.docverify.validation.domain;

/** The kinds of rule the engine knows how to evaluate. Admin chooses the type and the parameters. */
public enum RuleType {
    REQUIRED_DOCUMENT,
    MISSING_FIELD,
    DOCUMENT_EXPIRY,
    CROSS_DOCUMENT_MATCH
}
