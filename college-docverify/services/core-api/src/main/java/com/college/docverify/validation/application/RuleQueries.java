package com.college.docverify.validation.application;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.validation.domain.Rule;
import com.college.docverify.validation.domain.RuleRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** GET /rules: ADMIN and AUDITOR read the versioned rules. */
@Service
public class RuleQueries {

    private final RuleRepository rules;

    public RuleQueries(RuleRepository rules) {
        this.rules = rules;
    }

    @Transactional(readOnly = true)
    public List<RuleView> list(CurrentUser me) {
        if (me.role() != Role.ADMIN && me.role() != Role.AUDITOR) {
            throw DocVerifyException.forbidden("Only an admin or auditor can read rules.");
        }
        List<Rule> all = rules.findAll();
        return all.stream().map(RuleView::from).toList();
    }
}
