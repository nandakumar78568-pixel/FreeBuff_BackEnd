package com.college.docverify.validation.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in validation.infrastructure. */
public interface RuleRepository {

    List<Rule> findAll();

    List<Rule> findActive();

    Optional<Rule> findActiveByCode(String code);

    /** 0 when the code does not exist yet. */
    int maxVersionFor(String code);

    void deactivateAllFor(String code);

    /** Inserts a new rule version. */
    Rule save(Rule rule);
}
