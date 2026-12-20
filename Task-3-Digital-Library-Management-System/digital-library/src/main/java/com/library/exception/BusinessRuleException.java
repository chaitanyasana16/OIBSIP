package com.library.exception;

/**
 * Thrown when an operation violates a domain/business rule.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
