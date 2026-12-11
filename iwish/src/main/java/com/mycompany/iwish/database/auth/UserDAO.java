package com.mycompany.iwish.database.auth;


import com.mycompany.iwish.database.DatabaseConnection;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * All SQL for the Users table
 * This class only talks to the database: hashing passwords (BCrypt) and
 * validating input is done by the caller (the auth handler).
 */
public class UserDAO {

    private static final String COLUMNS =
            "user_id, full_name, email, password_hash, birthdate, bio, profile_picture";

    /*
     * Inserts a new user The password must already be hashed.
     * Sets and returns the generated user id.
     * Throws SQLIntegrityConstraintViolationException (a SQLException) if the email already exists.
     */
    public int register(User user) throws SQLException {
        String sql = "INSERT INTO Users (full_name, email, password_hash, birthdate, bio, profile_picture) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            setDate(ps, 4, user.getBirthdate());
            ps.setString(5, user.getBio());
            ps.setString(6, user.getProfilePicture());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    user.setUserId(id);
                    return id;
                }
            }
            throw new SQLException("User was inserted but no user_id was returned.");
        }
    }

    /* Returns the user with this email, or null if there is none-> Used in login */
    public User findByEmail(String email) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Users WHERE email = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /* Returns the user with this id, or null if there is none. */
    public User findById(int userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Users WHERE user_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /* True if an account with this email already exists. */
    public boolean emailExists(String email) throws SQLException {
        String sql = "SELECT 1 FROM Users WHERE email = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /* Settings: updates name, bio and picture. Returns true if the user was found. */
    public boolean updateProfile(int userId, String fullName, String bio,
                                 String profilePicture) throws SQLException {
        String sql = "UPDATE Users SET full_name = ?, bio = ?, profile_picture = ? "
                + "WHERE user_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, bio);
            ps.setString(3, profilePicture);
            ps.setInt(4, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /* Settings: stores a new password hash (already BCrypt-hashed). */
    public boolean updatePasswordHash(int userId, String newPasswordHash) throws SQLException {
        String sql = "UPDATE Users SET password_hash = ? WHERE user_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newPasswordHash);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    // helpers
 //turns querey result to object USER
    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getInt("user_id"));
        user.setFullName(rs.getString("full_name"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        Date birthdate = rs.getDate("birthdate");
        user.setBirthdate(birthdate == null ? null : birthdate.toLocalDate());
        user.setBio(rs.getString("bio"));
        user.setProfilePicture(rs.getString("profile_picture"));
        return user;
    }
//handles if bd is null
    private void setDate(PreparedStatement ps, int index, LocalDate date) throws SQLException {
        if (date == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setDate(index, Date.valueOf(date));
        }
    }
    
    
    
    public List<User> findAll() throws SQLException {
    String sql = "SELECT " + COLUMNS + " FROM Users ORDER BY full_name";
    try (Connection con = DatabaseConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {
        List<User> users = new ArrayList<>();
        while (rs.next()) {
            users.add(mapRow(rs));
        }
        return users;
    }
}
}