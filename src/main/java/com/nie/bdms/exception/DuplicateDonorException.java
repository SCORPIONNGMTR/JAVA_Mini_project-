package com.nie.bdms.exception;

/**
 * Thrown when attempting to register a donor with a duplicate phone number or email.
 */
public class DuplicateDonorException extends BdmsException {
    public DuplicateDonorException(String message) {
        super(message, 409);
    }
}
