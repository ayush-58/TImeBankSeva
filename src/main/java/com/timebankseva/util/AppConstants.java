package com.timebankseva.util;

import java.math.BigDecimal;

/**
 * Immutable application constants.
 * Demonstrates {@code final} class, {@code private} constructor, and {@code public static final} fields.
 */
public final class AppConstants {

    public static final String APP_NAME = "TimeBank Seva";
    public static final String APP_TAGLINE = "Let's make time for each other.";
    public static final String APP_VERSION = "2.0.0";

    public static final BigDecimal WELCOME_CREDITS = new BigDecimal("2.00");
    public static final BigDecimal MIN_DURATION_HOURS = new BigDecimal("0.50");
    public static final BigDecimal MAX_GENERAL_DURATION_HOURS = new BigDecimal("4.00");
    public static final BigDecimal MAX_DIGITAL_DURATION_HOURS = new BigDecimal("2.00");

    public static final int MIN_RATING_SCORE = 1;
    public static final int MAX_RATING_SCORE = 5;

    public static final String DEFAULT_DB_URL =
            "jdbc:mysql://localhost:3306/timebank_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    public static final String DEFAULT_DB_USER = "root";
    public static final String AUDIT_LOG_PATH = "logs/timebank-audit.log";

    private AppConstants() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}
