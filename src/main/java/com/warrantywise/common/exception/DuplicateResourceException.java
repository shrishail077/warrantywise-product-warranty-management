package com.warrantywise.common.exception;

/**
 * Thrown when creating or updating a resource violates uniqueness rules (e.g. duplicate serial number or active claim).
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
