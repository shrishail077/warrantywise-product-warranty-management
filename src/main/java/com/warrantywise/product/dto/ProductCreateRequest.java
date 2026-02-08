package com.warrantywise.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for creating a new catalog product with warranty duration.
 */
public record ProductCreateRequest(
        @Schema(description = "Unique stock keeping unit", example = "WW-LAP-1001")
        @NotBlank(message = "SKU is required")
        @Size(max = 64, message = "SKU must not exceed 64 characters")
        String sku,

        @Schema(description = "Product display name", example = "ProBook Ultra 15")
        @NotBlank(message = "Product name is required")
        @Size(max = 150, message = "Product name must not exceed 150 characters")
        String name,

        @Schema(description = "Product category", example = "Laptops")
        @NotBlank(message = "Category is required")
        @Size(max = 100, message = "Category must not exceed 100 characters")
        String category,

        @Schema(description = "Manufacturer or brand name", example = "ApexTech")
        @NotBlank(message = "Brand is required")
        @Size(max = 100, message = "Brand must not exceed 100 characters")
        String brand,

        @Schema(description = "Optional product specifications", example = "15-inch OLED laptop with 16GB RAM and 512GB NVMe SSD")
        @Size(max = 2000, message = "Description must not exceed 2000 characters")
        String description,

        @Schema(description = "Standard manufacturer warranty duration in months", example = "24")
        @NotNull(message = "Warranty duration in months is required")
        @Min(value = 1, message = "Warranty duration must be at least 1 month")
        @Max(value = 120, message = "Warranty duration must not exceed 120 months")
        Integer warrantyDurationMonths
) {
}
