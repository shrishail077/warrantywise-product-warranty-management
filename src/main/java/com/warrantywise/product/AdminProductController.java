package com.warrantywise.product;

import com.warrantywise.common.dto.ApiResponse;
import com.warrantywise.common.dto.PagedResponse;
import com.warrantywise.product.dto.ProductCreateRequest;
import com.warrantywise.product.dto.ProductResponse;
import com.warrantywise.product.dto.ProductUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Administrative endpoints for creating, updating, and toggling catalog products.
 */
@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
@Tag(name = "Admin - Products", description = "Admin management of products and warranty durations")
public class AdminProductController {

    private final ProductService productService;

    @PostMapping
    @Operation(summary = "Create a new product with warranty duration")
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(@Valid @RequestBody ProductCreateRequest request) {
        ProductResponse created = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Product created successfully", created));
    }

    @GetMapping
    @Operation(summary = "List all catalog products including inactive items")
    public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> listAllProducts(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok(productService.listAllProducts(pageable)));
    }

    @PutMapping("/{productId}")
    @Operation(summary = "Update product details and warranty duration")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody ProductUpdateRequest request
    ) {
        ProductResponse updated = productService.updateProduct(productId, request);
        return ResponseEntity.ok(ApiResponse.ok("Product updated successfully", updated));
    }

    @PatchMapping("/{productId}/activate")
    @Operation(summary = "Activate a product in the catalog")
    public ResponseEntity<ApiResponse<ProductResponse>> activateProduct(@PathVariable UUID productId) {
        ProductResponse updated = productService.setProductActive(productId, true);
        return ResponseEntity.ok(ApiResponse.ok("Product activated", updated));
    }

    @PatchMapping("/{productId}/deactivate")
    @Operation(summary = "Deactivate a product in the catalog")
    public ResponseEntity<ApiResponse<ProductResponse>> deactivateProduct(@PathVariable UUID productId) {
        ProductResponse updated = productService.setProductActive(productId, false);
        return ResponseEntity.ok(ApiResponse.ok("Product deactivated", updated));
    }
}
