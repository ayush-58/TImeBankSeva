package com.timebankseva.exception;

public class UnauthorizedException extends TimeBankException {
    public UnauthorizedException(String message) {
        super(message, 401);
    }

    public UnauthorizedException(String message, boolean forbidden) {
        super(message, forbidden ? 403 : 401);
    }
}
