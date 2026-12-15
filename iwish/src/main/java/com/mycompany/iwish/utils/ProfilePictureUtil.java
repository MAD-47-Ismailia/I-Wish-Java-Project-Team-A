package com.mycompany.iwish.utils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;

public class ProfilePictureUtil {

    /** Reads the stored picture file and returns it as Base64, or null if missing. */
    public static String toBase64(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) return null;
        try {
            Path p = Paths.get(storedPath);
            if (!Files.isRegularFile(p)) return null;
            return Base64.getEncoder().encodeToString(Files.readAllBytes(p));
        } catch (Exception e) {
            return null;
        }
    }
}