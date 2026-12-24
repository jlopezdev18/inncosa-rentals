package com.inncosa.rentals.users.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * SUPERADMIN can do everything, including managing admins and voiding payments. ADMIN can do
 * everything else and manages USER accounts and their permissions. A USER can only do what an admin
 * granted.
 */
public enum UserRole {
    SUPERADMIN,
    ADMIN,
    USER;

    /** What the role allows, given the permissions granted to the user (only used for USER). */
    public Set<Permission> effectivePermissions(Set<Permission> granted) {
        return switch (this) {
            case SUPERADMIN -> EnumSet.allOf(Permission.class);
            case ADMIN -> EnumSet.complementOf(EnumSet.of(Permission.PAYMENTS_VOID));
            case USER -> {
                EnumSet<Permission> allowed = EnumSet.noneOf(Permission.class);
                granted.stream().filter(Permission::grantable).forEach(allowed::add);
                yield allowed;
            }
        };
    }

    public boolean managesUsers() {
        return this != USER;
    }

    /** Whether a user with this role may create, edit or deactivate users with the other role. */
    public boolean canManage(UserRole target) {
        return switch (this) {
            case SUPERADMIN -> true;
            case ADMIN -> target == USER;
            case USER -> false;
        };
    }

    /** Admins recover a forgotten password by email, so they need one. */
    public boolean requiresEmail() {
        return this != USER;
    }
}
