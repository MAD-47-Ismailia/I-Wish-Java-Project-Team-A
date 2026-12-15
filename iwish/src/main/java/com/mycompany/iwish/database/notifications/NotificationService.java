package com.mycompany.iwish.database.notifications;

/**
 *
 * @author ghadaabdelrahman
 */

import com.mycompany.iwish.database.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

public class NotificationService {

    public boolean create(int userId, Integer wishId, String type, String message) {

        // Check the data before saving
        if (userId <= 0 || type == null || type.trim().isEmpty()
                || message == null || message.trim().isEmpty()) {
            System.out.println("Notification skipped: invalid data.");
            return false;
        }

        String sql = "INSERT INTO Notifications (user_id, wish_id, type, message) "
                   + "VALUES (?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            // Save NULL when there is no wish
            if (wishId == null) {
                stmt.setNull(2, Types.INTEGER);
            } else {
                stmt.setInt(2, wishId);
            }

            stmt.setString(3, type);
            stmt.setString(4, message);

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Could not save notification: " + e.getMessage());
            return false;
        }
    }
}