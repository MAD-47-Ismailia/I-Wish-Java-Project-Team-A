/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.auth;


import com.mycompany.iwish.utils.JsonResponseHandler;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Sign up and sign in logic: validates input, hashes passwords with BCrypt,
 * and uses UserDAO for the SQL. Every method returns the JSON response string
 * built by JsonResponseHandler.
 *
 * It does NOT remember who is logged in. The connection (ClientHandler) keeps
 * the user id after a successful login, and the server takes the identity from
 * the connection, never from the request.
 */
public class AuthHandler {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD = 8;
    private static final int MAX_PASSWORD = 72;   // BCrypt only uses the first 72 bytes

    private final UserDAO userDAO;

    public AuthHandler() {
        this(new UserDAO());
    }

    public AuthHandler(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    // register

    public String register(String fullName, String email, String password, LocalDate birthdate) {
        String name = fullName == null ? "" : fullName.trim();
        String mail = normalizeEmail(email);

        String problem = validateRegister(name, mail, password, birthdate);
        if (problem != null) {
            return JsonResponseHandler.error(problem);
        }

        try {
            // Friendly message first. The UNIQUE constraint below is the real guarantee.
            if (userDAO.emailExists(mail)) {
                return emailTaken();
            }
            String hash = BCrypt.hashpw(password, BCrypt.gensalt());
            User user = new User(name, mail, hash, birthdate);
            userDAO.register(user);

            return JsonResponseHandler.success("Account created.", userToMap(user));

        } catch (SQLIntegrityConstraintViolationException e) {
            // Two people registered the same email at the same moment
            return emailTaken();
        } catch (SQLException e) {
            e.printStackTrace();
            return serverError();
        }
    }

    // login

    public String login(String email, String password) {
        String mail = normalizeEmail(email);
        if (mail.isEmpty() || password == null || password.isEmpty()) {
            return invalidCredentials();
        }

        try {
            User user = userDAO.findByEmail(mail);

            // Same answer for "no such email" and "wrong password": don't reveal which emails exist
            if (user == null || !passwordMatches(password, user.getPasswordHash())) {
                return invalidCredentials();
            }

            return JsonResponseHandler.success("Welcome back.", userToMap(user));

        } catch (SQLException e) {
            e.printStackTrace();
            return serverError();
        }
    }

    //helpers

    /** Returns the first problem found, or null if everything is valid. */
    private String validateRegister(String name, String mail, String password, LocalDate birthdate) {
        if (name.isEmpty()) {
            return "Please enter your full name.";
        }
        if (name.length() > 100) {
            return "Name is too long (100 characters max).";
        }
        if (!EMAIL_PATTERN.matcher(mail).matches() || mail.length() > 255) {
            return "Please enter a valid email address.";
        }
        if (!isValidPassword(password)) {
            return "Password must be 8 to 72 characters.";
        }
        if (birthdate == null) {
            return "Please choose your birthday.";
        }
        if (birthdate.isAfter(LocalDate.now())) {
            return "Birthday can't be in the future.";
        }
        return null;
    }

    /**
     * The user data the client is allowed to see. A Map is used (not the User object)
     * so the password hash can never be sent, and the date goes out as plain text
     * (Gson cannot serialize LocalDate without an adapter).
     */
    private Map<String, Object> userToMap(User user) {
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("userId", user.getUserId());
        map.put("fullName", user.getFullName());
        map.put("email", user.getEmail());
        map.put("birthdate", user.getBirthdate() == null ? null : user.getBirthdate().toString());
        map.put("bio", user.getBio());
        map.put("profilePicture", user.getProfilePicture());
        return map;
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private boolean isValidPassword(String password) {
        if (password == null) {
            return false;
        }
        int length = password.length();
        int bytes = password.getBytes(StandardCharsets.UTF_8).length;
        return length >= MIN_PASSWORD && length <= MAX_PASSWORD && bytes <= MAX_PASSWORD;
    }

    private boolean passwordMatches(String password, String hash) {
        try {
            return hash != null && BCrypt.checkpw(password, hash);
        } catch (IllegalArgumentException e) {
            return false;   // stored hash is not a valid BCrypt hash
        }
    }
    
    // Update profile (Settings screen)

    public String updateProfile(
            int userId,
            String fullName,
            String bio,
            String profilePicture
    ) {
        String name = fullName == null ? "" : fullName.trim();
        String userBio = bio == null ? "" : bio.trim();

        if (name.isEmpty()) {
            return JsonResponseHandler.error("Please enter your full name.");
        }

        if (name.length() > 100) {
            return JsonResponseHandler.error("Name is too long (100 characters max).");
        }

        try {
            User user = userDAO.findById(userId);

            if (user == null) {
                return serverError();
            }

            String pictureToSave = profilePicture == null
                    ? user.getProfilePicture()
                    : profilePicture;

            userDAO.updateProfile(
                    userId,
                    name,
                    userBio,
                    pictureToSave
            );

            User updatedUser = userDAO.findById(userId);

            if (updatedUser == null) {
                return serverError();
            }

            return JsonResponseHandler.success(
                    "Profile updated successfully.",
                    userToMap(updatedUser)
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return serverError();
        }
    }

        // change password (Settings screen)

    public String changePassword(int userId, String currentPassword, String newPassword) {
        if (currentPassword == null || currentPassword.isEmpty()) {
            return JsonResponseHandler.error("Please enter your current password.");
        }
        if (!isValidPassword(newPassword)) {
            return JsonResponseHandler.error("New password must be 8 to 72 characters.");
        }

        try {
            User user = userDAO.findById(userId);
            if (user == null) {
                return serverError();
            }
            if (!passwordMatches(currentPassword, user.getPasswordHash())) {
                return JsonResponseHandler.error("Your current password isn't correct.");
            }

            String newHash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
            userDAO.updatePasswordHash(userId, newHash);

            return JsonResponseHandler.success("Password updated.", null);

        } catch (SQLException e) {
            e.printStackTrace();
            return serverError();
        }
    }

    private String emailTaken() {
        return JsonResponseHandler.error("An account with this email already exists.");
    }

    private String invalidCredentials() {
        return JsonResponseHandler.error("Incorrect email or password.");
    }

    private String serverError() {
        return JsonResponseHandler.error("Something went wrong. Please try again.");
    }
}