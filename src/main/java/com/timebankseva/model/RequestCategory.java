package com.timebankseva.model;

/**
 * Categories of help exchanged on TimeBank Seva, encapsulating domain rules
 * such as maximum duration and volunteer verification requirements.
 */
public enum RequestCategory {
    DIGITAL_HELP("Digital Help", 2.0, false),
    TUTORING("Tutoring & Life Skills", 4.0, false),
    ERRANDS("Errands & Essentials", 4.0, true),
    COMPANIONSHIP("Companionship & Walks", 4.0, true);

    private final String displayName;
    private final double maxDurationHours;
    private final boolean requiresVerifiedVolunteer;

    RequestCategory(String displayName, double maxDurationHours, boolean requiresVerifiedVolunteer) {
        this.displayName = displayName;
        this.maxDurationHours = maxDurationHours;
        this.requiresVerifiedVolunteer = requiresVerifiedVolunteer;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getMaxDurationHours() {
        return maxDurationHours;
    }

    public boolean requiresVerifiedVolunteer() {
        return requiresVerifiedVolunteer;
    }

    public static RequestCategory fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Category is required");
        }
        return RequestCategory.valueOf(value.trim().toUpperCase());
    }
}
