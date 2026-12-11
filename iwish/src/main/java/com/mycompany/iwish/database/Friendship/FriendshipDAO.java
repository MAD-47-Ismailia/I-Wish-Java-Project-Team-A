/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.Friendship;




import com.mycompany.iwish.database.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class FriendshipDAO {

    private static final String COLUMNS = "requester_id, receiver_id, status, created_at";



    /** Inserts a new friendship row  */
    /** Inserts a new friendship row */
    public boolean insert(Friendship f) throws SQLException {
        String sql = "INSERT INTO Friendships (requester_id, receiver_id, status, created_at) "
                   + "VALUES (?, ?, ?, CURRENT_TIMESTAMP)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, f.getRequesterId());
            ps.setInt(2, f.getReceiverId());
            ps.setString(3, f.getStatus() == null ? "PENDING" : f.getStatus());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean areFriends(int userA, int userB) throws SQLException {
        String sql = "SELECT 1 FROM Friendships "
                   + "WHERE ((requester_id = ? AND receiver_id = ?) "
                   + "OR (requester_id = ? AND receiver_id = ?)) "
                   + "AND status = 'ACCEPTED'";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userA);
            ps.setInt(2, userB);
            ps.setInt(3, userB);
            ps.setInt(4, userA);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }


    public List<Friendship> findAcceptedByUser(int userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Friendships "
                   + "WHERE (requester_id = ? OR receiver_id = ?) AND status = 'ACCEPTED' "
                   + "ORDER BY created_at DESC";
        return queryList(sql, userId, userId);
    }


    public List<Friendship> findPendingForReceiver(int receiverId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Friendships "
                   + "WHERE receiver_id = ? AND status = 'PENDING' "
                   + "ORDER BY created_at DESC";
        return queryList(sql, receiverId);
    }


    public boolean existsBetween(int userA, int userB) throws SQLException {
        String sql = "SELECT 1 FROM Friendships "
                   + "WHERE (requester_id = ? AND receiver_id = ?) OR (requester_id = ? AND receiver_id = ?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userA); ps.setInt(2, userB); ps.setInt(3, userB); ps.setInt(4, userA);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }


    public boolean updateStatus(int requesterId, int receiverId, String newStatus) throws SQLException {
        String sql = "UPDATE Friendships SET status = ? WHERE requester_id = ? AND receiver_id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, requesterId);
            ps.setInt(3, receiverId);
            return ps.executeUpdate() > 0;
        }
    }


    public boolean delete(int requesterId, int receiverId) throws SQLException {
        String sql = "DELETE FROM Friendships WHERE requester_id = ? AND receiver_id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, requesterId);
            ps.setInt(2, receiverId);
            return ps.executeUpdate() > 0;
        }
    }

    public int findUserIdByEmail(String email) throws SQLException {
        String sql = "SELECT user_id FROM Users WHERE email = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    public String getUserName(int userId) throws SQLException {
        String sql = "SELECT full_name FROM Users WHERE user_id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : "Unknown";
            }
        }
    }

    public String getUserProfilePicture(int userId) throws SQLException {
        String sql = "SELECT profile_picture FROM Users WHERE user_id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    public int countWishes(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Wishes WHERE user_id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }


    private List<Friendship> queryList(String sql, int... params) throws SQLException {
        List<Friendship> out = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setInt(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(map(rs));
                }
            }
        }
        return out;
    }


    private Friendship map(ResultSet rs) throws SQLException {
        Friendship f = new Friendship();
        f.setRequesterId(rs.getInt("requester_id"));
        f.setReceiverId(rs.getInt("receiver_id"));
        f.setStatus(rs.getString("status"));
        Timestamp ts = rs.getTimestamp("created_at");
        f.setCreatedAt(ts == null ? null : ts.toLocalDateTime());
        return f;
    }
}
