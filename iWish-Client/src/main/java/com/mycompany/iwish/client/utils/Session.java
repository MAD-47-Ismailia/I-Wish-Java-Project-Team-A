package com.mycompany.iwish.client.utils;

// Holds the logged-in user's data on the client, for display only.
// The server is the real source of truth (it keeps its own session per connection).
public class Session {

    private static Integer userId;
    private static String fullName;
    private static String email;
    private static String bio;
    private static String profilePicture;

    private Session() {
    }

    public static void set(int id, String name, String mail) {
        set(id, name, mail, null, null);
    }

    public static void set(int id, String name, String mail, String userBio, String picturePath) {
        userId = id;
        fullName = name;
        email = mail;
        bio = userBio;
        profilePicture = picturePath;
    }

    public static void updateProfile(String name, String userBio, String picturePath) {
        fullName = name;
        bio = userBio;
        profilePicture = picturePath;
    }

    public static void clear() {
        userId = null;
        fullName = null;
        email = null;
        bio = null;
        profilePicture = null;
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

    public static String getProfilePicture() {
        return profilePicture;
    }
}
