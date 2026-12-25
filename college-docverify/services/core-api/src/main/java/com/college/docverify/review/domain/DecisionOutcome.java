package com.college.docverify.review.domain;

/** What a human reviewer can decide. AI findings are advice only; they never decide. */
public enum DecisionOutcome {
    APPROVE,
    REQUEST_CORRECTION,
    REJECT
}
