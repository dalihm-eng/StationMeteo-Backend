package com.stationmeteo.exception;

/**
 * Exception levee en cas de violation d'unicite ou de regle metier.
 */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
