package com.warrantywise.repair;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for authorized service centers.
 */
public interface ServiceCenterRepository extends JpaRepository<ServiceCenter, UUID> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"userAccount"})
    Optional<ServiceCenter> findWithUserById(UUID id);

    Optional<ServiceCenter> findByUserAccountId(UUID userId);

    @EntityGraph(attributePaths = {"userAccount"})
    Page<ServiceCenter> findByActiveTrue(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"userAccount"})
    Page<ServiceCenter> findAll(Pageable pageable);
}
