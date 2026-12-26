package com.inncosa.rentals.users.domain;

/**
 * What a user may do in the app. An admin chooses them for each USER; SUPERADMIN and ADMIN get them
 * from their role (see {@link UserRole#effectivePermissions}).
 */
public enum Permission {
    CLIENTS_VIEW,
    CLIENTS_CREATE,
    CLIENTS_EDIT,
    RENTALS_VIEW,
    RENTALS_CREATE,
    RENTALS_EDIT,
    /** Cancel a draft or a reservation that has not gone out. */
    RENTALS_CANCEL,
    PAYMENTS_REGISTER,
    /** Only the superadmin has it; it cannot be granted. */
    PAYMENTS_VOID,
    CALENDAR_VIEW,
    EQUIPMENT_VIEW,
    EQUIPMENT_EDIT,
    EQUIPMENT_STATUS,
    REPORTS_VIEW,
    AUDIT_VIEW;

    public static final String AUTHORITY_PREFIX = "PERM_";

    public String authority() {
        return AUTHORITY_PREFIX + name();
    }

    /** Whether an admin can give it to a USER. */
    public boolean grantable() {
        return this != PAYMENTS_VOID;
    }
}
