package com.warrantywise.product;

import com.warrantywise.common.exception.DuplicateResourceException;
import com.warrantywise.product.dto.ProductCreateRequest;
import com.warrantywise.product.dto.ProductResponse;
import com.warrantywise.product.dto.ProductUpdateRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository, new ProductMapper());
    }

    @Test
    void createProduct_shouldNormalizeSkuAndSaveWarrantyDuration() {
        ProductCreateRequest request = new ProductCreateRequest(
                " ww-lap-01 ",
                "ProBook 15",
                "Laptops",
                "ApexTech",
                "15-inch business laptop",
                24
        );
        when(productRepository.existsBySkuIgnoreCase("WW-LAP-01")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        ProductResponse response = productService.createProduct(request);

        assertThat(response.sku()).isEqualTo("WW-LAP-01");
        assertThat(response.warrantyDurationMonths()).isEqualTo(24);
        assertThat(response.active()).isTrue();
    }

    @Test
    void createProduct_shouldRejectDuplicateSku() {
        ProductCreateRequest request = new ProductCreateRequest(
                "WW-LAP-01",
                "ProBook 15",
                "Laptops",
                "ApexTech",
                null,
                12
        );
        when(productRepository.existsBySkuIgnoreCase("WW-LAP-01")).thenReturn(true);

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("WW-LAP-01");
    }

    @Test
    void updateAndToggleProduct_shouldUpdateFieldsAndActiveStatus() {
        UUID productId = UUID.randomUUID();
        Product existing = Product.builder()
                .id(productId)
                .sku("WW-LAP-01")
                .name("ProBook 15")
                .category("Laptops")
                .brand("ApexTech")
                .warrantyDurationMonths(12)
                .active(true)
                .build();

        when(productRepository.findById(productId)).thenReturn(Optional.of(existing));
        when(productRepository.existsBySkuIgnoreCaseAndIdNot("WW-LAP-02", productId)).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse updated = productService.updateProduct(productId, new ProductUpdateRequest(
                "ww-lap-02",
                "ProBook 15 Gen 2",
                "Laptops",
                "ApexTech",
                "Updated model",
                36
        ));

        assertThat(updated.sku()).isEqualTo("WW-LAP-02");
        assertThat(updated.warrantyDurationMonths()).isEqualTo(36);

        ProductResponse deactivated = productService.setProductActive(productId, false);
        assertThat(deactivated.active()).isFalse();
    }
}
