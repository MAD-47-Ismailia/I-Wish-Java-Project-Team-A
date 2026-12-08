package com.mycompany.iwish.database.auth;


import java.time.LocalDate;

/*
 * One row of the Users table.
 * passwordHash is the BCrypt hash. It must never be sent to the client.
 */

public class User {

    private int userId;
    private String fullName;
    private String email;
    private String passwordHash;
    private LocalDate birthdate;      // nullable
    private String bio;               // nullable
    private String profilePicture;    // nullable (a file path)

    public User() { }

    public User(String fullName, String email, String passwordHash, LocalDate birthdate) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.birthdate = birthdate;
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public LocalDate getBirthdate() { return birthdate; }
    public void setBirthdate(LocalDate birthdate) { this.birthdate = birthdate; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getProfilePicture() { return profilePicture; }
    public void setProfilePicture(String profilePicture) { this.profilePicture = profilePicture; }

    /* The hash is deliberately left out so it can't end up in logs. */
    @Override
    public String toString() {
        return "User{userId=" + userId + ", fullName=" + fullName + ", email=" + email + "}";
    }
}
