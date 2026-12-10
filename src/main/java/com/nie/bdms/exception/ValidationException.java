package com.nie.bdms.exception;

/**
 * Thrown when input validation fails for donor registration, blood requests, or updates.
 */
public class ValidationException extends BdmsException {
    public ValidationException(String message) {
        super(message, 400);
    }
}
