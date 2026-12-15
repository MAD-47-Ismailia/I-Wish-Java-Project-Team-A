package com.mycompany.iwish.database.giftdelivery;

import com.mycompany.iwish.database.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GiftDeliveryDAO {

    public int createDelivery(GiftDelivery delivery) throws SQLException {
        String sql = "INSERT INTO Gift_Deliveries (user_id, wish_id, message, video_path) VALUES (?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, delivery.getUserId());
            ps.setInt(2, delivery.getWishId());
            ps.setString(3, delivery.getMessage());
            ps.setString(4, delivery.getVideoPath());

            if (ps.executeUpdate() == 0) {
                return -1;
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    public GiftDelivery getDeliveryById(int deliveryId) throws SQLException {
        String sql = "SELECT delivery_id, user_id, wish_id, message, video_path FROM Gift_Deliveries WHERE delivery_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, deliveryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapDelivery(rs) : null;
            }
        }
    }

    public GiftDelivery getDeliveryByWishId(int wishId) throws SQLException {
        String sql = "SELECT delivery_id, user_id, wish_id, message, video_path FROM Gift_Deliveries WHERE wish_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, wishId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapDelivery(rs) : null;
            }
        }
    }

    public List<GiftDelivery> getDeliveriesByUser(int userId) throws SQLException {
        String sql = "SELECT delivery_id, user_id, wish_id, message, video_path FROM Gift_Deliveries WHERE user_id = ? ORDER BY delivery_id DESC";
        List<GiftDelivery> deliveries = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    deliveries.add(mapDelivery(rs));
                }
            }
        }
        return deliveries;
    }

    public boolean updateDelivery(int deliveryId, int userId, String message, String videoPath) throws SQLException {
        String sql = "UPDATE Gift_Deliveries SET message = ?, video_path = ? WHERE delivery_id = ? AND user_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, message);
            ps.setString(2, videoPath);
            ps.setInt(3, deliveryId);
            ps.setInt(4, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteDelivery(int deliveryId, int userId) throws SQLException {
        String sql = "DELETE FROM Gift_Deliveries WHERE delivery_id = ? AND user_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, deliveryId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public Integer getWishOwnerId(int wishId) throws SQLException {
        String sql = "SELECT user_id FROM Wishes WHERE wish_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, wishId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("user_id") : null;
            }
        }
    }

    public boolean deliveryExistsForWish(int wishId) throws SQLException {
        String sql = "SELECT 1 FROM Gift_Deliveries WHERE wish_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, wishId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private GiftDelivery mapDelivery(ResultSet rs) throws SQLException {
        return new GiftDelivery(
                rs.getInt("delivery_id"),
                rs.getInt("user_id"),
                rs.getInt("wish_id"),
                rs.getString("message"),
                rs.getString("video_path")
        );
    }
}
