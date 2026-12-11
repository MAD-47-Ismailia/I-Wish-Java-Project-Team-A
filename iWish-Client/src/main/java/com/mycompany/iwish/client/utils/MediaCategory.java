package com.mycompany.iwish.client.utils;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Client-side media categories, size limits, and pre-upload file validation.
 */
public enum MediaCategory {

    PROFILE_PICTURE(
            "profile_pictures",
            5L * 1024 * 1024,
            setOf("png", "jpg", "jpeg"),
            "PNG or JPG"
    ),
    WISHLIST(
            "wishlist",
            10L * 1024 * 1024,
            setOf("png", "jpg", "jpeg", "gif"),
            "PNG, JPG, or GIF"
    ),
    GIFT_VIDEO(
            "gift_videos",
            100L * 1024 * 1024,
            setOf("mp4", "m4v", "mov", "avi", "webm"),
            "MP4, M4V, MOV, AVI, or WEBM"
    );

    private final String folderName;
    private final long maxBytes;
    private final Set<String> allowedExtensions;
    private final String allowedLabel;

    MediaCategory(String folderName, long maxBytes, Set<String> allowedExtensions, String allowedLabel) {
        this.folderName = folderName;
        this.maxBytes = maxBytes;
        this.allowedExtensions = allowedExtensions;
        this.allowedLabel = allowedLabel;
    }

    public String getFolderName() {
        return folderName;
    }

    public long getMaxBytes() {
        return maxBytes;
    }

    public String validateLocalFile(File file) {
        if (file == null || !file.exists() || !file.isFile()) {
            return "Please choose an existing file.";
        }
        long length = file.length();
        if (length <= 0) {
            return "The selected file is empty.";
        }
        if (length > maxBytes) {
            return "File is too large. Maximum allowed size is " + (maxBytes / (1024L * 1024L)) + " MB.";
        }
        String ext = extractExtension(file.getName());
        if (ext == null || !allowedExtensions.contains(ext)) {
            return "Unsupported file type. Please choose a " + allowedLabel + " file.";
        }
        return null;
    }

    public static MediaCategory fromFolderName(String folderName) {
        if (folderName == null) {
            return null;
        }
        String normalized = folderName.trim().toLowerCase(Locale.ROOT);
        for (MediaCategory category : values()) {
            if (category.folderName.equals(normalized)) {
                return category;
            }
        }
        return null;
    }

    public static String extractExtension(String filename) {
        if (filename == null) {
            return null;
        }
        int dot = filename.lastIndexOf('.');
        if (dot <= 0 || dot == filename.length() - 1) {
            return null;
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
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
