package com.warrantywise.product;

import com.warrantywise.common.dto.PagedResponse;
import com.warrantywise.common.exception.DuplicateResourceException;
import com.warrantywise.common.exception.ResourceNotFoundException;
import com.warrantywise.product.dto.ProductCreateRequest;
import com.warrantywise.product.dto.ProductResponse;
import com.warrantywise.product.dto.ProductUpdateRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.UUID;

/**
 * Business service managing the WarrantyWise product catalog and warranty duration settings.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request) {
        String normalizedSku = normalizeSku(request.sku());
        if (productRepository.existsBySkuIgnoreCase(normalizedSku)) {
            throw new DuplicateResourceException("A product with SKU '" + normalizedSku + "' already exists.");
        }

        Product product = Product.builder()
                .sku(normalizedSku)
                .name(request.name().trim())
                .category(request.category().trim())
                .brand(request.brand().trim())
                .description(trimToNull(request.description()))
                .warrantyDurationMonths(request.warrantyDurationMonths())
                .active(Boolean.TRUE)
                .build();

        Product saved = productRepository.save(product);
        log.info("Created product {} (SKU={}) with {} months warranty", saved.getId(), saved.getSku(), saved.getWarrantyDurationMonths());
        return productMapper.toResponse(saved);
    }

    @Transactional
    public ProductResponse updateProduct(UUID productId, ProductUpdateRequest request) {
        Product product = findEntityById(productId);
        String normalizedSku = normalizeSku(request.sku());
        if (productRepository.existsBySkuIgnoreCaseAndIdNot(normalizedSku, productId)) {
            throw new DuplicateResourceException("Another product with SKU '" + normalizedSku + "' already exists.");
        }

        product.setSku(normalizedSku);
        product.setName(request.name().trim());
        product.setCategory(request.category().trim());
        product.setBrand(request.brand().trim());
        product.setDescription(trimToNull(request.description()));
        product.setWarrantyDurationMonths(request.warrantyDurationMonths());

        Product updated = productRepository.save(product);
        log.info("Updated product {} (SKU={})", updated.getId(), updated.getSku());
        return productMapper.toResponse(updated);
    }

    @Transactional
    public ProductResponse setProductActive(UUID productId, boolean active) {
        Product product = findEntityById(productId);
        product.setActive(active);
        Product updated = productRepository.save(product);
        log.info("Set product {} active={}", updated.getId(), active);
        return productMapper.toResponse(updated);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(UUID productId) {
        return productMapper.toResponse(findEntityById(productId));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> listActiveProducts(String category, Pageable pageable) {
        Page<Product> page = StringUtils.hasText(category)
                ? productRepository.findByCategoryIgnoreCaseAndActiveTrue(category.trim(), pageable)
                : productRepository.findByActiveTrue(pageable);
        return PagedResponse.from(page.map(productMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> listAllProducts(Pageable pageable) {
        return PagedResponse.from(productRepository.findAll(pageable).map(productMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public Product findEntityById(UUID productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));
    }

    private String normalizeSku(String sku) {
        return sku.trim().toUpperCase();
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
