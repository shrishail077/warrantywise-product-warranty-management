package com.warrantywise.claim;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for warranty claims and active claim checks.
 */
public interface WarrantyClaimRepository extends JpaRepository<WarrantyClaim, UUID> {

    boolean existsByRegistrationIdAndStatusIn(UUID registrationId, Collection<ClaimStatus> statuses);

    @EntityGraph(attributePaths = {"registration", "registration.product", "customer", "customer.userAccount"})
    Optional<WarrantyClaim> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"registration", "registration.product", "customer"})
    Page<WarrantyClaim> findByCustomerId(UUID customerId, Pageable pageable);

    @EntityGraph(attributePaths = {"registration", "registration.product", "customer"})
    Page<WarrantyClaim> findByCustomerIdAndStatus(UUID customerId, ClaimStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"registration", "registration.product", "customer"})
    Page<WarrantyClaim> findByStatus(ClaimStatus status, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"registration", "registration.product", "customer"})
    Page<WarrantyClaim> findAll(Pageable pageable);
}
