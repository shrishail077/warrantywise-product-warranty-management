package com.warrantywise.common.exception;

/**
 * Thrown when a claim or repair status transition violates the allowed lifecycle state machine.
 */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
