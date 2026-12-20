package com.timebankseva.model;

public class SeniorMember extends CommunityMember {

    public SeniorMember() {
        super();
    }

    public SeniorMember(Long id, String fullName, String email, String area, String bio, boolean verified, String phone) {
        super(id, fullName, email, area, bio, verified, phone);
    }

    @Override
    public Role getRole() {
        return Role.SENIOR;
    }

    @Override
    public String getRoleBadge() {
        return "Senior Mentor";
    }

    @Override
    public String getPermissionsSummary() {
        return "Can post help requests, share wisdom/tutoring skills, and earn or spend time credits.";
    }
}
