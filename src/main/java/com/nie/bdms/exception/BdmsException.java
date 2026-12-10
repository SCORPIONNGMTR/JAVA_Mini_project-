package com.nie.bdms.exception;

/**
 * Base runtime exception for all Blood Donation Management System errors.
 */
public class BdmsException extends RuntimeException {
    private final int httpStatus;

    public BdmsException(String message, int httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public BdmsException(String message, int httpStatus, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
