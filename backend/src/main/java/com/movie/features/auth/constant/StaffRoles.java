package com.movie.features.auth.constant;

public final class StaffRoles {
    public static final String ADMIN = "ADMIN";
    public static final String EDITOR = "EDITOR";
    public static final String ADMIN_ONLY = "hasRole('" + ADMIN + "')";
    public static final String STAFF_ONLY = "hasAnyRole('" + ADMIN + "', '" + EDITOR + "')";

    private StaffRoles() {}

    public static boolean isStaff(String role) {
        return ADMIN.equals(role) || EDITOR.equals(role);
    }
}
