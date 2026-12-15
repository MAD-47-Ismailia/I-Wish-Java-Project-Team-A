package com.mycompany.iwish.client.utils;

/** Shared initials formatting for profile avatar fallbacks. */
public final class AvatarInitials {

    private AvatarInitials() {
    }

    public static String fromName(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }
        StringBuilder initials = new StringBuilder(2);
        for (String part : name.trim().split("\\s+")) {
            if (!part.isEmpty()) {
                initials.append(Character.toUpperCase(part.charAt(0)));
                if (initials.length() == 2) {
                    break;
                }
            }
        }
        return initials.toString();
    }
}
