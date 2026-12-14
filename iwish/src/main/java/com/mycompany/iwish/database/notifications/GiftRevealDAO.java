/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.notifications;

/**
 *
 * @author ghadaabdelrahman
 */
import com.mycompany.iwish.database.DatabaseConnection;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class GiftRevealDAO {

    // Data about one wish: who owns it and what item it is
    public static final class WishInfo {

        public final int ownerId;
        public final String itemName;
        public final BigDecimal price;
        public final String imagePath;

        public WishInfo(int ownerId, String itemName, BigDecimal price, String imagePath) {
            this.ownerId = ownerId;
            this.itemName = itemName;
            this.price = price;
            this.imagePath = imagePath;
        }
    }

    // Data about a gift that was already delivered
    public static final class DeliveryInfo {

        public final String delivererName;
        public final String message;
        public final String videoPath;

        public DeliveryInfo(String delivererName, String message, String videoPath) {
            this.delivererName = delivererName;
            this.message = message;
            this.videoPath = videoPath;
        }
    }

    // Get the owner, item name, and price of a wish. Returns null if the wish does not exist.
    public WishInfo findWish(int wishId) throws SQLException {
        String sql = "SELECT w.user_id, i.name, i.price, i.image_path "
                + "FROM Wishes w JOIN Items i ON w.item_id = i.item_id "
                + "WHERE w.wish_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new WishInfo(
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getBigDecimal("price"),
                        rs.getString("image_path"));
            }
        }
    }

    // Check if this user has contributed to this wish
    public boolean hasContributed(int userId, int wishId) throws SQLException {
        String sql = "SELECT 1 FROM Contributions WHERE contributor_id = ? AND wish_id = ? LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean areAcceptedFriends(int userId, int otherUserId) throws SQLException {
        String sql = "SELECT 1 FROM Friendships WHERE status = 'ACCEPTED' "
                + "AND ((requester_id = ? AND receiver_id = ?) "
                + "OR (requester_id = ? AND receiver_id = ?)) LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, otherUserId);
            stmt.setInt(3, otherUserId);
            stmt.setInt(4, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean hasDelivery(int wishId) throws SQLException {
        String sql = "SELECT 1 FROM Gift_Deliveries WHERE wish_id = ? LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Total money contributed to a wish (0 if nobody contributed yet)
    public BigDecimal getTotalContributed(int wishId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM Contributions WHERE wish_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    // All user ids that contributed to this wish (each id appears once)
    public List<Integer> getContributorIds(int wishId) throws SQLException {
        String sql = "SELECT DISTINCT contributor_id FROM Contributions WHERE wish_id = ?";
        List<Integer> ids = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    // Full names of all contributors to this wish
    public List<String> getContributorNames(int wishId) throws SQLException {
        String sql = "SELECT DISTINCT u.full_name FROM Contributions c "
                + "JOIN Users u ON c.contributor_id = u.user_id "
                + "WHERE c.wish_id = ? ORDER BY u.full_name";
        List<String> names = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    names.add(rs.getString("full_name"));
                }
            }
        }
        return names;
    }

    // Full name of one user, or "Unknown" if not found
    public String getUserName(int userId) throws SQLException {
        String sql = "SELECT full_name FROM Users WHERE user_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getString("full_name") : "Unknown";
            }
        }
    }

    // Save the gift. Returns the new delivery id.
    // If a gift already exists for this wish, the UNIQUE constraint throws an error.
    public int insertDelivery(int deliveredBy, int wishId, String message, String videoPath)
            throws SQLException {
        String lockSql = "SELECT wish_id FROM Wishes WHERE wish_id = ? FOR UPDATE";
        String existsSql = "SELECT 1 FROM Gift_Deliveries WHERE wish_id = ? LIMIT 1";
        String insertSql = "INSERT INTO Gift_Deliveries (delivered_by, wish_id, message, video_path) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                // Serialize delivery with contributions by locking the same Wishes row.
                try (PreparedStatement lockStmt = con.prepareStatement(lockSql)) {
                    lockStmt.setInt(1, wishId);
                    try (ResultSet rs = lockStmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Wish does not exist.");
                        }
                    }
                }

                try (PreparedStatement existsStmt = con.prepareStatement(existsSql)) {
                    existsStmt.setInt(1, wishId);
                    try (ResultSet rs = existsStmt.executeQuery()) {
                        if (rs.next()) {
                            throw new IllegalStateException("A gift has already been delivered for this wish.");
                        }
                    }
                }

                int deliveryId;
                try (PreparedStatement stmt = con.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    stmt.setInt(1, deliveredBy);
                    stmt.setInt(2, wishId);
                    stmt.setString(3, message);
                    stmt.setString(4, videoPath);
                    stmt.executeUpdate();
                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Delivery ID was not generated.");
                        }
                        deliveryId = keys.getInt(1);
                    }
                }

                con.commit();
                return deliveryId;
            } catch (SQLException | RuntimeException ex) {
                try {
                    con.rollback();
                } catch (SQLException rollbackError) {
                    ex.addSuppressed(rollbackError);
                }
                throw ex;
            }
        }
    }

    // Get the delivered gift for a wish. Returns null if no gift was delivered yet.
    public DeliveryInfo findDelivery(int wishId) throws SQLException {
        String sql = "SELECT u.full_name, g.message, g.video_path "
                + "FROM Gift_Deliveries g JOIN Users u ON g.delivered_by = u.user_id "
                + "WHERE g.wish_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new DeliveryInfo(
                        rs.getString("full_name"),
                        rs.getString("message"),
                        rs.getString("video_path"));
            }
        }
    }
}
