package com.timebankseva.model;

public enum Role {
    SENIOR,
    STUDENT,
    COORDINATOR;

    public static Role fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Role is required");
        }
        return Role.valueOf(value.trim().toUpperCase());
    }
}
