package com.college.docverify.consent.application;

import com.college.docverify.common.model.ConsentPurpose;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.consent.domain.ConsentRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ConsentQueries {

    private final ConsentRepository consents;

    public ConsentQueries(ConsentRepository consents) {
        this.consents = consents;
    }

    public List<ConsentView> list(CurrentUser me) {
        return consents.findByUser(me.id()).stream().map(ConsentView::from).toList();
    }

    /** For other modules: has this user given this consent and not withdrawn it? */
    public boolean hasActive(UUID userId, ConsentPurpose purpose) {
        return consents.findActive(userId, purpose).isPresent();
    }
}