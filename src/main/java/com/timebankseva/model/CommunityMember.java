package com.timebankseva.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Abstract base class representing any member of TimeBank Seva.
 * Demonstrates abstraction, encapsulation, inheritance, and polymorphism.
 */
public abstract class CommunityMember implements Auditable, Verifiable {
    private static int memberObjectsCreated = 0;

    private Long id;
    private String fullName;
    private String email;
    private String passwordHash;
    private String area;
    private String bio;
    private boolean verified;
    private String phone;
    private Instant createdAt;
    private double averageRating;
    private List<Skill> skills = new ArrayList<>();

    protected CommunityMember() {
        memberObjectsCreated++;
    }

    protected CommunityMember(Long id, String fullName, String email, String area, String bio, boolean verified, String phone) {
        memberObjectsCreated++;
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.area = area;
        this.bio = bio;
        this.verified = verified;
        this.phone = phone;
    }

    public static int getMemberObjectsCreated() {
        return memberObjectsCreated;
    }

    /**
     * Template method marked {@code final} so subclasses cannot alter the core identity format.
     */
    public final String getMemberCardSummary() {
        return String.format("%s (%s) — %s [%s]",
                fullName != null ? fullName : "Unknown",
                getRoleBadge(),
                area != null ? area : "N/A",
                getVerificationBadge());
    }

    public abstract Role getRole();

    public abstract String getRoleBadge();

    public abstract String getPermissionsSummary();

    public boolean canVerifyMembers() {
        return false;
    }

    public boolean canManageCommunityPool() {
        return false;
    }

    public boolean canAcceptRequest(HelpRequest request) {
        if (request == null || this.id == null) {
            return false;
        }
        if (this.id.equals(request.getRequesterId())) {
            return false;
        }
        RequestCategory cat = RequestCategory.fromString(request.getCategory());
        return !cat.requiresVerifiedVolunteer() || this.verified;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public void setAverageRating(double averageRating) {
        this.averageRating = averageRating;
    }

    public List<Skill> getSkills() {
        return Collections.unmodifiableList(skills);
    }

    public void setSkills(List<Skill> skills) {
        this.skills = skills != null ? new ArrayList<>(skills) : new ArrayList<>();
    }
}
