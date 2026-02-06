package com.warrantywise.common.exception;

/**
 * Thrown when a warranty claim is submitted for a product whose warranty period has expired.
 */
public class WarrantyExpiredException extends BusinessRuleException {

    public WarrantyExpiredException(String message) {
        super(message);
    }
}
