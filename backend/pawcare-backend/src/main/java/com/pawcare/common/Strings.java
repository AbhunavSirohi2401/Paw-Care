package com.pawcare.common;

public final class Strings {
    private Strings() {}

    public static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    /** Returns a SQL LIKE pattern for case-insensitive contains, or null when the filter is empty. */
    public static String like(String s) {
        return isBlank(s) ? null : "%" + s.trim().toLowerCase() + "%";
    }

    public static String trimToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }
}
