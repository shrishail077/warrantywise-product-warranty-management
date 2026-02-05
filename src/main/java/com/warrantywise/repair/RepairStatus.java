package com.warrantywise.repair;

import com.warrantywise.claim.ClaimStatus;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Repair execution lifecycle states corresponding to assigned claim progress.
 */
public enum RepairStatus {
    ASSIGNED,
    IN_REPAIR,
    REPAIRED,
    COMPLETED;

    private static final Map<RepairStatus, Set<RepairStatus>> ALLOWED_TRANSITIONS = Map.of(
            ASSIGNED, EnumSet.of(IN_REPAIR),
            IN_REPAIR, EnumSet.of(REPAIRED),
            REPAIRED, EnumSet.of(COMPLETED),
            COMPLETED, EnumSet.noneOf(RepairStatus.class)
    );

    public boolean canTransitionTo(RepairStatus target) {
        return target != null && ALLOWED_TRANSITIONS.getOrDefault(this, EnumSet.noneOf(RepairStatus.class)).contains(target);
    }

    public ClaimStatus toClaimStatus() {
        return switch (this) {
            case ASSIGNED -> ClaimStatus.ASSIGNED;
            case IN_REPAIR -> ClaimStatus.IN_REPAIR;
            case REPAIRED -> ClaimStatus.REPAIRED;
            case COMPLETED -> ClaimStatus.COMPLETED;
        };
    }
}
