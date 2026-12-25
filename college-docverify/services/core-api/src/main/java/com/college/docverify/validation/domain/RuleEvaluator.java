package com.college.docverify.validation.domain;

/** One rule type (Specification pattern). A new check is a new evaluator class, not new engine code. */
public interface RuleEvaluator {

    RuleType type();

    RuleOutcome evaluate(Rule rule, RuleContext context);
}
