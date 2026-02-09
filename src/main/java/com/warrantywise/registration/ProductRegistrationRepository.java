package com.warrantywise.registration;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for product registrations and serial number lookups.
 */
public interface ProductRegistrationRepository extends JpaRepository<ProductRegistration, UUID> {

    boolean existsBySerialNumberIgnoreCase(String serialNumber);

    @EntityGraph(attributePaths = {"product", "customer"})
    Optional<ProductRegistration> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"product", "customer"})
    Optional<ProductRegistration> findWithDetailsBySerialNumberIgnoreCase(String serialNumber);

    @EntityGraph(attributePaths = {"product", "customer"})
    Page<ProductRegistration> findByCustomerId(UUID customerId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"product", "customer"})
    Page<ProductRegistration> findAll(Pageable pageable);
}
