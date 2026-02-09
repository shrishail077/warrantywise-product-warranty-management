package com.warrantywise.registration;

import com.warrantywise.common.exception.BusinessRuleException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Pure domain calculator for warranty start/expiry computation and eligibility checks.
 */
@Component
@RequiredArgsConstructor
public class WarrantyCalculator {

    private final Clock clock;

    public LocalDate currentDate() {
        return LocalDate.now(clock);
    }

    public void validatePurchaseDate(LocalDate purchaseDate) {
        LocalDate today = currentDate();
        if (purchaseDate.isAfter(today)) {
            throw new BusinessRuleException("Purchase date cannot be in the future.");
        }
    }

    public LocalDate calculateExpiryDate(LocalDate purchaseDate, int warrantyDurationMonths) {
        if (warrantyDurationMonths <= 0) {
            throw new BusinessRuleException("Warranty duration must be greater than zero months.");
        }
        return purchaseDate.plusMonths(warrantyDurationMonths);
    }

    public boolean isUnderWarranty(LocalDate warrantyExpiryDate) {
        LocalDate today = currentDate();
        return !today.isAfter(warrantyExpiryDate);
    }

    public long calculateRemainingDays(LocalDate warrantyExpiryDate) {
        LocalDate today = currentDate();
        if (today.isAfter(warrantyExpiryDate)) {
            return 0L;
        }
        return ChronoUnit.DAYS.between(today, warrantyExpiryDate);
    }
}
