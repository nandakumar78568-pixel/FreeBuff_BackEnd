package com.college.docverify.validation.domain;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Evaluates every active rule against one context. Pure Java, no Spring, no database:
 * it is easy to test and the same engine serves every admission category.
 */
public class RuleEngine {

    private final Map<RuleType, RuleEvaluator> evaluators = new EnumMap<>(RuleType.class);

    public RuleEngine(List<RuleEvaluator> evaluators) {
        for (RuleEvaluator evaluator : evaluators) {
            this.evaluators.put(evaluator.type(), evaluator);
        }
    }

    public List<Evaluation> evaluate(List<Rule> rules, RuleContext context) {
        List<Evaluation> results = new ArrayList<>();
        for (Rule rule : rules) {
            if (!rule.active()) {
                continue;
            }
            RuleEvaluator evaluator = evaluators.get(rule.type());
            RuleOutcome outcome = evaluator == null
                    ? RuleOutcome.notApplicable("No evaluator for rule type " + rule.type())
                    : evaluator.evaluate(rule, context);
            results.add(new Evaluation(rule, outcome));
        }
        return results;
    }
}
