package com.college.docverify.validation.domain;

/** One rule and the outcome it produced in a run. */
public record Evaluation(Rule rule, RuleOutcome outcome) {
}
