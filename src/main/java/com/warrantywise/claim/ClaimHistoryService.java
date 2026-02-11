package com.warrantywise.claim;

import com.warrantywise.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Records and queries immutable audit trail entries for warranty claim status transitions.
 */
@Service
@RequiredArgsConstructor
public class ClaimHistoryService {

    private final ClaimHistoryRepository claimHistoryRepository;
    private final Clock clock;

    @Transactional
    public ClaimHistory recordTransition(
            WarrantyClaim claim,
            ClaimStatus previousStatus,
            ClaimStatus newStatus,
            UserPrincipal actor,
            String remarks
    ) {
        ClaimHistory entry = ClaimHistory.builder()
                .claim(claim)
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .changedBy(actor.getEmail())
                .changedByRole(actor.getRole().name())
                .remarks(remarks)
                .changedAt(OffsetDateTime.now(clock))
                .build();
        return claimHistoryRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<ClaimHistory> getHistoryForClaim(UUID claimId) {
        return claimHistoryRepository.findByClaimIdOrderByChangedAtAsc(claimId);
    }
}
