package com.scc.util;

/** Role and account-status constants plus case-insensitive checks (roles edited by Admin are stored UPPERCASE). */
public final class Roles {
    private Roles() {}

    public static final String FRONT_DESK = "Front Desk Agent";
    public static final String HOUSEKEEPING = "Housekeeping Supervisor";
    public static final String ADMIN = "System Administrator";

    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_PENDING = "PENDING";

    public static boolean isAdmin(String role) { return ADMIN.equalsIgnoreCase(role); }
    public static boolean isFrontDesk(String role) { return FRONT_DESK.equalsIgnoreCase(role); }
    public static boolean isApproved(String status) { return STATUS_APPROVED.equalsIgnoreCase(status); }
}
