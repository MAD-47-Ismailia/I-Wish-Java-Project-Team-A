
package com.mycompany.iwish.client.utils;

// Holds the logged-in user's data on the client, for display only.
public class Session {

    private static Integer userId;
    private static String fullName;
    private static String email;
    private static String bio;

    private Session() {
    }

    public static void set(int id, String name, String mail, String userBio) {
        userId = id;
        fullName = name;
        email = mail;
        bio = userBio;
    }

    // Temporary compatibility with existing calls.
    public static void set(int id, String name, String mail) {
        set(id, name, mail, "");
    }

    public static void clear() {
        userId = null;
        fullName = null;
        email = null;
        bio = null;
    }

    public static boolean isLoggedIn() {
        return userId != null;
    }

    public static int getUserId() {
        if (userId == null) {
            throw new IllegalStateException("No user is logged in.");
        }
        return userId;
    }

    public static String getFullName() {
        return fullName;
    }

    public static String getEmail() {
        return email;
    }

    public static String getBio() {
        return bio;
    }

    public static void setBio(String userBio) {
        bio = userBio;
    }

    public static void setFullName(String name) {
        fullName = name;
    }
}
