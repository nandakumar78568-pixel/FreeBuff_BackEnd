package com.college.docverify.admission.domain;

import com.college.docverify.common.error.DocVerifyException;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * The application lifecycle. This enum is the ONE place that knows which status changes are allowed,
 * so an illegal transition is impossible anywhere in the code base.
 *
 * DRAFT -> SUBMITTED -> PROCESSING -> UNDER_REVIEW -> APPROVED | REJECTED
 *                                  \-> CORRECTION_REQUESTED -> SUBMITTED (applicant re-uploads)
 * DRAFT, CORRECTION_REQUESTED -> WITHDRAWN
 */
public enum ApplicationStatus {
    DRAFT,
    SUBMITTED,
    PROCESSING,
    UNDER_REVIEW,
    CORRECTION_REQUESTED,
    APPROVED,
    REJECTED,
    WITHDRAWN;

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED = new EnumMap<>(ApplicationStatus.class);

    static {
        ALLOWED.put(DRAFT, EnumSet.of(SUBMITTED, WITHDRAWN));
        ALLOWED.put(SUBMITTED, EnumSet.of(PROCESSING));
        ALLOWED.put(PROCESSING, EnumSet.of(UNDER_REVIEW, CORRECTION_REQUESTED));
        ALLOWED.put(UNDER_REVIEW, EnumSet.of(APPROVED, CORRECTION_REQUESTED, REJECTED));   // human decision + reason
        ALLOWED.put(CORRECTION_REQUESTED, EnumSet.of(SUBMITTED, WITHDRAWN));
        ALLOWED.put(APPROVED, EnumSet.noneOf(ApplicationStatus.class));
        ALLOWED.put(REJECTED, EnumSet.noneOf(ApplicationStatus.class));
        ALLOWED.put(WITHDRAWN, EnumSet.noneOf(ApplicationStatus.class));
    }

    public boolean canTransitionTo(ApplicationStatus next) {
        return ALLOWED.get(this).contains(next);
    }

    /** Returns next if the change is allowed, otherwise throws a 409. */
    public ApplicationStatus transitionTo(ApplicationStatus next) {
        if (!canTransitionTo(next)) {
            throw DocVerifyException.conflict("illegal-status-transition", "Illegal status change",
                    "An application cannot move from " + this + " to " + next + ".");
        }
        return next;
    }

    public Set<ApplicationStatus> allowedNext() {
        return Collections.unmodifiableSet(ALLOWED.get(this));
    }

    /** The applicant may edit the form only in these two states. */
    public boolean isEditable() {
        return this == DRAFT || this == CORRECTION_REQUESTED;
    }
}
