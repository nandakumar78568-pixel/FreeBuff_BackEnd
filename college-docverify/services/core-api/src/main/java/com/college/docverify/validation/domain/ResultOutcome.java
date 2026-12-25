package com.college.docverify.validation.domain;

/** The result of one rule in one run. */
public enum ResultOutcome {
    PASS,
    FAIL,
    NOT_APPLICABLE      // not enough data yet, for example no OCR result for this document
}
