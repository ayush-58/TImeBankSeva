package com.timebankseva.model;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Interface marking entities that record creation timestamps.
 * Demonstrates Java 8+ {@code default} and {@code static} interface methods.
 */
public interface Auditable {
    DateTimeFormatter READABLE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
            .withZone(ZoneId.systemDefault());

    Instant getCreatedAt();

    default String getFormattedCreatedAt() {
        Instant ts = getCreatedAt();
        return ts != null ? READABLE_FORMAT.format(ts) : "Just now";
    }

    static String formatNow() {
        return READABLE_FORMAT.format(Instant.now());
    }
}
