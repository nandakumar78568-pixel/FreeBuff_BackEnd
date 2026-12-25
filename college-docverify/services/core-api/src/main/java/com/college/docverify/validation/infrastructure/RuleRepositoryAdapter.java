package com.college.docverify.validation.infrastructure;

import com.college.docverify.validation.domain.Rule;
import com.college.docverify.validation.domain.RuleRepository;
import com.college.docverify.validation.domain.RuleType;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class RuleRepositoryAdapter implements RuleRepository {

    private final SpringDataRuleRepository jpa;
    private final Clock clock;

    RuleRepositoryAdapter(SpringDataRuleRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public List<Rule> findAll() {
        return jpa.findAllByOrderByCodeAscVersionAsc().stream().map(RuleRepositoryAdapter::toDomain).toList();
    }

    @Override
    public List<Rule> findActive() {
        return jpa.findAllByActiveTrueOrderByCodeAsc().stream().map(RuleRepositoryAdapter::toDomain).toList();
    }

    @Override
    public Optional<Rule> findActiveByCode(String code) {
        return jpa.findByCodeAndActiveTrue(code).map(RuleRepositoryAdapter::toDomain);
    }

    @Override
    public int maxVersionFor(String code) {
        return jpa.maxVersion(code);
    }

    @Override
    public void deactivateAllFor(String code) {
        List<RuleEntity> active = jpa.findAllByCodeAndActiveTrue(code);
        for (RuleEntity entity : active) {
            entity.deactivate();
        }
        jpa.saveAllAndFlush(active);
    }

    @Override
    public Rule save(Rule rule) {
        RuleEntity entity = RuleEntity.of(rule.code(), rule.name(), rule.type().name(),
                RuleParamsCodec.write(rule.params()), rule.severity(), rule.version(), clock.instant());
        return toDomain(jpa.saveAndFlush(entity));
    }

    private static Rule toDomain(RuleEntity e) {
        return new Rule(e.getId(), e.getCode(), e.getName(), RuleType.valueOf(e.getType()),
                RuleParamsCodec.read(e.getParams()), e.getSeverity(), e.getVersion(), e.isActive());
    }
}
