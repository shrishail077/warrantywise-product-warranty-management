package com.warrantywise.claim;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Lifecycle states of a warranty repair claim with explicit transition rules.
 */
public enum ClaimStatus {
    SUBMITTED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    ASSIGNED,
    IN_REPAIR,
    REPAIRED,
    COMPLETED;

    private static final Map<ClaimStatus, Set<ClaimStatus>> ALLOWED_TRANSITIONS = Map.of(
            SUBMITTED, EnumSet.of(UNDER_REVIEW, APPROVED, REJECTED),
            UNDER_REVIEW, EnumSet.of(APPROVED, REJECTED),
            APPROVED, EnumSet.of(ASSIGNED),
            REJECTED, EnumSet.noneOf(ClaimStatus.class),
            ASSIGNED, EnumSet.of(IN_REPAIR),
            IN_REPAIR, EnumSet.of(REPAIRED),
            REPAIRED, EnumSet.of(COMPLETED),
            COMPLETED, EnumSet.noneOf(ClaimStatus.class)
    );

    private static final Set<ClaimStatus> TERMINAL_STATUSES = EnumSet.of(REJECTED, COMPLETED);

    public boolean canTransitionTo(ClaimStatus target) {
        return target != null && ALLOWED_TRANSITIONS.getOrDefault(this, EnumSet.noneOf(ClaimStatus.class)).contains(target);
    }

    public boolean isTerminal() {
        return TERMINAL_STATUSES.contains(this);
    }

    public static Set<ClaimStatus> activeStatuses() {
        return EnumSet.complementOf(EnumSet.copyOf(TERMINAL_STATUSES));
    }
}
