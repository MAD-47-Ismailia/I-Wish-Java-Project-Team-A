/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.notifications;

import com.mycompany.iwish.database.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    // Get all notifications belonging to a user
    public List<Notification> getNotifications(int userId)
            throws SQLException {

        String sql =
                "SELECT notification_id, user_id, wish_id, " +
                "type, message, is_read, created_at " +
                "FROM Notifications " +
                "WHERE user_id = ? " +
                "ORDER BY created_at DESC";

        List<Notification> notifications = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    notifications.add(mapRow(rs));
                }
            }
        }

        return notifications;
    }

    // Get the number of unread notifications
    public int getUnreadCount(int userId) throws SQLException {

        String sql =
                "SELECT COUNT(*) FROM Notifications " +
                "WHERE user_id = ? AND is_read = FALSE";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        return 0;
    }

    // Mark one notification as read
    public boolean markAsRead(int userId, int notificationId)
            throws SQLException {

        String sql =
                "UPDATE Notifications " +
                "SET is_read = TRUE " +
                "WHERE notification_id = ? AND user_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, notificationId);
            stmt.setInt(2, userId);

            return stmt.executeUpdate() > 0;
        }
    }

    // Mark all notifications as read
    public int markAllAsRead(int userId) throws SQLException {

        String sql =
                "UPDATE Notifications " +
                "SET is_read = TRUE " +
                "WHERE user_id = ? AND is_read = FALSE";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            return stmt.executeUpdate();
        }
    }

    // Delete all notifications belonging to a user
    public int clearNotifications(int userId) throws SQLException {

        String sql =
                "DELETE FROM Notifications WHERE user_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            return stmt.executeUpdate();
        }
    }

    // Convert one ResultSet row into a Notification object
    private Notification mapRow(ResultSet rs) throws SQLException {

        Notification notification = new Notification();

        notification.setNotificationId(
                rs.getInt("notification_id"));

        notification.setUserId(
                rs.getInt("user_id"));

        int wishId = rs.getInt("wish_id");

        notification.setWishId(
                rs.wasNull() ? null : wishId);

        notification.setType(
                rs.getString("type"));

        notification.setMessage(
                rs.getString("message"));

        notification.setRead(
                rs.getBoolean("is_read"));

        Timestamp timestamp = rs.getTimestamp("created_at");

        notification.setCreatedAt(
                timestamp == null ? null : timestamp.toLocalDateTime());

        return notification;
    }
}
