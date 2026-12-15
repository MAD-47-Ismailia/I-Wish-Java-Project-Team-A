package com.mycompany.iwish.storage;

import com.mycompany.iwish.database.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Verifies database-backed authorization for uploaded and downloaded media files.
 */
public class FileAuthorizationDAO {

    public boolean isAuthorizedForProfilePicture(int userId, String relativePath) throws SQLException {
        String sql = "SELECT 1 FROM Users u "
                + "WHERE u.profile_picture = ? "
                + "AND ("
                + "    u.user_id = ? "
                + "    OR EXISTS ("
                + "        SELECT 1 FROM Friendships f "
                + "        WHERE ((f.requester_id = ? AND f.receiver_id = u.user_id) "
                + "            OR (f.requester_id = u.user_id AND f.receiver_id = ?))"
                + "    ) "
                + "    OR EXISTS ("
                + "        SELECT 1 FROM Conversation_Participants cp1 "
                + "        JOIN Conversation_Participants cp2 ON cp1.conversation_id = cp2.conversation_id "
                + "        WHERE cp1.user_id = ? AND cp2.user_id = u.user_id"
                + "    )"
                + ") LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, relativePath);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            ps.setInt(4, userId);
            ps.setInt(5, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isAuthorizedForWishlistImage(int userId, String relativePath) throws SQLException {
        String sql = "SELECT 1 FROM Items i "
                + "WHERE i.image_path = ? "
                + "AND ("
                + "    i.created_by IS NULL "
                + "    OR i.created_by = ? "
                + "    OR EXISTS (SELECT 1 FROM Wishes w WHERE w.item_id = i.item_id AND w.user_id = ?) "
                + "    OR EXISTS ("
                + "        SELECT 1 FROM Wishes w "
                + "        JOIN Friendships f ON f.status = 'ACCEPTED' "
                + "            AND ((f.requester_id = ? AND f.receiver_id = w.user_id) "
                + "              OR (f.requester_id = w.user_id AND f.receiver_id = ?)) "
                + "        WHERE w.item_id = i.item_id"
                + "    )"
                + ") LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, relativePath);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            ps.setInt(4, userId);
            ps.setInt(5, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isAuthorizedForGiftVideo(int userId, String relativePath) throws SQLException {
        String sql = "SELECT 1 FROM Gift_Deliveries g "
                + "JOIN Wishes w ON g.wish_id = w.wish_id "
                + "WHERE g.video_path = ? "
                + "AND ("
                + "    g.delivered_by = ? "
                + "    OR w.user_id = ? "
                + "    OR EXISTS (SELECT 1 FROM Contributions c WHERE c.wish_id = w.wish_id AND c.contributor_id = ?)"
                + ") LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, relativePath);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            ps.setInt(4, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isAuthorizedToUploadGiftVideo(int userId, int wishId) throws SQLException {
        String sql = "SELECT 1 FROM Wishes w "
                + "WHERE w.wish_id = ? "
                + "AND w.user_id <> ? "
                + "AND EXISTS ("
                + "    SELECT 1 FROM Friendships f "
                + "    WHERE f.status = 'ACCEPTED' "
                + "    AND ((f.requester_id = ? AND f.receiver_id = w.user_id) "
                + "      OR (f.requester_id = w.user_id AND f.receiver_id = ?))"
                + ") "
                + "AND EXISTS ("
                + "    SELECT 1 FROM Contributions c WHERE c.wish_id = w.wish_id AND c.contributor_id = ?"
                + ") LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, wishId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            ps.setInt(4, userId);
            ps.setInt(5, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isStoredPathReferenced(String relativePath) throws SQLException {
        String sql = "SELECT 1 FROM Users WHERE profile_picture = ? "
                + "UNION ALL SELECT 1 FROM Items WHERE image_path = ? "
                + "UNION ALL SELECT 1 FROM Gift_Deliveries WHERE video_path = ? "
                + "LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, relativePath);
            ps.setString(2, relativePath);
            ps.setString(3, relativePath);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
