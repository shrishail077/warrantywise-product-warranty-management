package com.warrantywise.registration;

import com.warrantywise.registration.dto.ProductRegistrationResponse;
import com.warrantywise.registration.dto.WarrantyStatusResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Maps {@link ProductRegistration} entities to registration and warranty status DTOs.
 */
@Component
@RequiredArgsConstructor
public class ProductRegistrationMapper {

    private final WarrantyCalculator warrantyCalculator;

    public ProductRegistrationResponse toResponse(ProductRegistration registration) {
        boolean underWarranty = warrantyCalculator.isUnderWarranty(registration.getWarrantyExpiryDate());
        long remainingDays = warrantyCalculator.calculateRemainingDays(registration.getWarrantyExpiryDate());

        return new ProductRegistrationResponse(
                registration.getId(),
                registration.getCustomer().getId(),
                registration.getCustomer().getFullName(),
                registration.getProduct().getId(),
                registration.getProduct().getSku(),
                registration.getProduct().getName(),
                registration.getProduct().getBrand(),
                registration.getSerialNumber(),
                registration.getPurchaseDate(),
                registration.getWarrantyStartDate(),
                registration.getWarrantyExpiryDate(),
                registration.getProduct().getWarrantyDurationMonths(),
                underWarranty,
                remainingDays,
                registration.getInvoiceNumber(),
                registration.getCreatedAt()
        );
    }

    public WarrantyStatusResponse toWarrantyStatusResponse(ProductRegistration registration) {
        boolean underWarranty = warrantyCalculator.isUnderWarranty(registration.getWarrantyExpiryDate());
        long remainingDays = warrantyCalculator.calculateRemainingDays(registration.getWarrantyExpiryDate());
        String statusMessage = underWarranty
                ? "Product is under active warranty (" + remainingDays + " days remaining)."
                : "Warranty expired on " + registration.getWarrantyExpiryDate() + ".";

        return new WarrantyStatusResponse(
                registration.getId(),
                registration.getSerialNumber(),
                registration.getProduct().getId(),
                registration.getProduct().getName(),
                registration.getPurchaseDate(),
                registration.getWarrantyStartDate(),
                registration.getWarrantyExpiryDate(),
                underWarranty,
                remainingDays,
                statusMessage
        );
    }
}
