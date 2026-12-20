package com.timebankseva.model;

/**
 * Factory creating the appropriate CommunityMember subclass for a given role.
 */
public final class MemberFactory {
    private MemberFactory() {
    }

    public static CommunityMember create(Role role) {
        return switch (role) {
            case SENIOR -> new SeniorMember();
            case STUDENT -> new StudentMember();
            case COORDINATOR -> new CoordinatorMember();
        };
    }

    public static CommunityMember create(String roleName) {
        return create(Role.fromString(roleName));
    }
}
