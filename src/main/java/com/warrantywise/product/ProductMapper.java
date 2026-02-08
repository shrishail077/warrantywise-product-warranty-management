package com.warrantywise.product;

import com.warrantywise.product.dto.ProductResponse;
import org.springframework.stereotype.Component;

/**
 * Maps {@link Product} entities to API response DTOs.
 */
@Component
public class ProductMapper {

    public ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getCategory(),
                product.getBrand(),
                product.getDescription(),
                product.getWarrantyDurationMonths(),
                Boolean.TRUE.equals(product.getActive()),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
