package com.movie.shared.constant;

public final class StaffRoles {
    public static final String ADMIN = "ADMIN";
    public static final String EDITOR = "EDITOR";

    private StaffRoles() {}

    public static boolean isStaff(String role) {
        return ADMIN.equals(role) || EDITOR.equals(role);
    }
}
