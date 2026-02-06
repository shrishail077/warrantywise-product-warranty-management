package com.warrantywise.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repository for managing catalog products.
 */
public interface ProductRepository extends JpaRepository<Product, UUID> {

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, UUID id);

    Page<Product> findByActiveTrue(Pageable pageable);

    Page<Product> findByCategoryIgnoreCaseAndActiveTrue(String category, Pageable pageable);
}
