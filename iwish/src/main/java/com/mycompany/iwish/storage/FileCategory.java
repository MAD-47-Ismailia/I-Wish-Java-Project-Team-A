package com.mycompany.iwish.storage;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Supported server-managed media storage categories.
 */
public enum FileCategory {

    PROFILE_PICTURE(
            "profile_pictures",
            "iwish.max.profile.bytes",
            "IWISH_MAX_PROFILE_BYTES",
            5L * 1024 * 1024,
            setOf("png", "jpg", "jpeg")
    ),
    WISHLIST(
            "wishlist",
            "iwish.max.wishlist.bytes",
            "IWISH_MAX_WISHLIST_BYTES",
            10L * 1024 * 1024,
            setOf("png", "jpg", "jpeg", "gif")
    ),
    GIFT_VIDEO(
            "gift_videos",
            "iwish.max.video.bytes",
            "IWISH_MAX_VIDEO_BYTES",
            100L * 1024 * 1024,
            setOf("mp4", "m4v", "mov", "avi", "webm")
    );

    private final String folderName;
    private final String maxBytesProperty;
    private final String maxBytesEnv;
    private final long defaultMaxBytes;
    private final Set<String> allowedExtensions;

    FileCategory(
            String folderName,
            String maxBytesProperty,
            String maxBytesEnv,
            long defaultMaxBytes,
            Set<String> allowedExtensions
    ) {
        this.folderName = folderName;
        this.maxBytesProperty = maxBytesProperty;
        this.maxBytesEnv = maxBytesEnv;
        this.defaultMaxBytes = defaultMaxBytes;
        this.allowedExtensions = allowedExtensions;
    }

    public String getFolderName() {
        return folderName;
    }

    public Set<String> getAllowedExtensions() {
        return allowedExtensions;
    }

    public boolean isAllowedExtension(String extension) {
        return extension != null && allowedExtensions.contains(extension.toLowerCase(Locale.ROOT));
    }

    public long getMaxBytes() {
        String prop = System.getProperty(maxBytesProperty);
        if (prop != null && !prop.trim().isEmpty()) {
            try {
                long parsed = Long.parseLong(prop.trim());
                if (parsed > 0) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        String env = System.getenv(maxBytesEnv);
        if (env != null && !env.trim().isEmpty()) {
            try {
                long parsed = Long.parseLong(env.trim());
                if (parsed > 0) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return defaultMaxBytes;
    }

    public static FileCategory fromFolderName(String folderName) {
        if (folderName == null) {
            return null;
        }
        String normalized = folderName.trim().toLowerCase(Locale.ROOT);
        for (FileCategory category : values()) {
            if (category.folderName.equals(normalized)) {
                return category;
            }
        }
        return null;
    }

    public static FileCategory parse(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (FileCategory category : values()) {
            if (category.name().equals(normalized)
                    || category.folderName.equalsIgnoreCase(value.trim())) {
                return category;
            }
        }
        return null;
    }

    public static String contentTypeForExtension(String ext) {
        if (ext == null) {
            return "application/octet-stream";
        }
        switch (ext.toLowerCase(Locale.ROOT)) {
            case "png":
                return "image/png";
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "gif":
                return "image/gif";
            case "mp4":
            case "m4v":
                return "video/mp4";
            case "mov":
                return "video/quicktime";
            case "avi":
                return "video/x-msvideo";
            case "webm":
                return "video/webm";
            default:
                return "application/octet-stream";
        }
    }

    private static Set<String> setOf(String... values) {
        Set<String> set = new HashSet<>();
        Collections.addAll(set, values);
        return Collections.unmodifiableSet(set);
    }
}
