package com.timebankseva.exception;

public class BusinessRuleException extends TimeBankException {
    public BusinessRuleException(String message) {
        super(message, 400);
    }
}
