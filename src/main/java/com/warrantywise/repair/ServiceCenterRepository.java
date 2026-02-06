package com.warrantywise.repair;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for authorized service centers.
 */
public interface ServiceCenterRepository extends JpaRepository<ServiceCenter, UUID> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByEmailIgnoreCase(String email);

    Optional<ServiceCenter> findByUserAccountId(UUID userId);

    Page<ServiceCenter> findByActiveTrue(Pageable pageable);
}
