package com.nie.bdms.exception;

/**
 * Thrown when a requested donor, blood request, or record cannot be found.
 */
public class EntityNotFoundException extends BdmsException {
    public EntityNotFoundException(String message) {
        super(message, 404);
    }
}
