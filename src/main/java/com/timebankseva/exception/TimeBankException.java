package com.timebankseva.exception;

/**
 * Base runtime exception for domain and business rule errors in TimeBank Seva.
 */
public class TimeBankException extends RuntimeException {
    private final int statusCode;

    public TimeBankException(String message) {
        this(message, 400);
    }

    public TimeBankException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public TimeBankException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = 500;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
