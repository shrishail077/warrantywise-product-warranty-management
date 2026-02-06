package com.warrantywise.common.exception;

/**
 * Thrown when a domain business invariant is violated.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
