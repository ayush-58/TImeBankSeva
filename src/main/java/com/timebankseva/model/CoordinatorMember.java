package com.timebankseva.model;

public class CoordinatorMember extends CommunityMember {

    public CoordinatorMember() {
        super();
    }

    public CoordinatorMember(Long id, String fullName, String email, String area, String bio, boolean verified, String phone) {
        super(id, fullName, email, area, bio, verified, phone);
    }

    @Override
    public Role getRole() {
        return Role.COORDINATOR;
    }

    @Override
    public String getRoleBadge() {
        return "Community Coordinator";
    }

    @Override
    public String getPermissionsSummary() {
        return "Can verify volunteers, resolve disputes, manage community credit pool, and export reports.";
    }

    @Override
    public boolean canVerifyMembers() {
        return true;
    }

    @Override
    public boolean canManageCommunityPool() {
        return true;
    }
}
