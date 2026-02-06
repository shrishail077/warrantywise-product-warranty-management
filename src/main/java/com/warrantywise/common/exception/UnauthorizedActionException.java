package com.warrantywise.common.exception;

/**
 * Thrown when an authenticated user attempts to access or modify a resource they do not own.
 */
public class UnauthorizedActionException extends RuntimeException {

    public UnauthorizedActionException(String message) {
        super(message);
    }
}
