package com.timebankseva.model;

public class StudentMember extends CommunityMember {

    public StudentMember() {
        super();
    }

    public StudentMember(Long id, String fullName, String email, String area, String bio, boolean verified, String phone) {
        super(id, fullName, email, area, bio, verified, phone);
    }

    @Override
    public Role getRole() {
        return Role.STUDENT;
    }

    @Override
    public String getRoleBadge() {
        return "Student Volunteer";
    }

    @Override
    public String getPermissionsSummary() {
        return "Can accept help requests, learn from seniors, earn service certificates, and spend credits.";
    }
}
