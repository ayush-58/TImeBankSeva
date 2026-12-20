package com.timebankseva.model;

/**
 * Interface representing community entities that can be Coordinator-verified.
 */
public interface Verifiable {
    boolean isVerified();

    void setVerified(boolean verified);

    default String getVerificationBadge() {
        return isVerified() ? "Verified Member" : "Pending Verification";
    }
}
