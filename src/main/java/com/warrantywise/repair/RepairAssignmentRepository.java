package com.warrantywise.repair;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for repair assignments linked to warranty claims and service centers.
 */
public interface RepairAssignmentRepository extends JpaRepository<RepairAssignment, UUID> {

    boolean existsByClaimId(UUID claimId);

    @EntityGraph(attributePaths = {
            "claim", "claim.registration", "claim.registration.product",
            "claim.customer", "claim.customer.userAccount",
            "serviceCenter", "serviceCenter.userAccount"
    })
    Optional<RepairAssignment> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"claim", "serviceCenter"})
    Optional<RepairAssignment> findByClaimId(UUID claimId);

    @EntityGraph(attributePaths = {
            "claim", "claim.registration", "claim.registration.product",
            "claim.customer", "serviceCenter"
    })
    Page<RepairAssignment> findByServiceCenterId(UUID serviceCenterId, Pageable pageable);

    @EntityGraph(attributePaths = {
            "claim", "claim.registration", "claim.registration.product",
            "claim.customer", "serviceCenter"
    })
    Page<RepairAssignment> findByServiceCenterIdAndStatus(UUID serviceCenterId, RepairStatus status, Pageable pageable);
}
