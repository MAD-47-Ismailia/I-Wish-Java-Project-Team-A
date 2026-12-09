
package com.mycompany.iwish.database.notifications;

import com.mycompany.iwish.utils.JsonResponseHandler;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class NotificationHandler {

    private final NotificationDAO notificationDAO;

    public NotificationHandler() {
        this(new NotificationDAO());
    }

    public NotificationHandler(NotificationDAO notificationDAO) {
        this.notificationDAO = notificationDAO;
    }

    // Get all notifications
    public String getNotifications(int userId) {

        try {
            List<Notification> notifications =
                    notificationDAO.getNotifications(userId);

            List<Map<String, Object>> data = new ArrayList<>();

            for (Notification notification : notifications) {
                data.add(notificationToMap(notification));
            }

            return JsonResponseHandler.success(
                    "Notifications retrieved successfully.",
                    data);

        } catch (SQLException e) {
            e.printStackTrace();

            return serverError();
        }
    }

    // Get unread notifications count
    public String getUnreadCount(int userId) {

        try {
            int count = notificationDAO.getUnreadCount(userId);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("unreadCount", count);

            return JsonResponseHandler.success(
                    "Unread count retrieved successfully.",
                    data);

        } catch (SQLException e) {
            e.printStackTrace();

            return serverError();
        }
    }

    // Mark one notification as read
    public String markAsRead(int userId, int notificationId) {

        try {
            boolean updated =
                    notificationDAO.markAsRead(userId, notificationId);

            if (!updated) {
                return JsonResponseHandler.error(
                        "Notification not found.");
            }

            return JsonResponseHandler.success(
                    "Notification marked as read.",
                    null);

        } catch (SQLException e) {
            e.printStackTrace();

            return serverError();
        }
    }

    // Mark all notifications as read
    public String markAllAsRead(int userId) {

        try {
            int updated =
                    notificationDAO.markAllAsRead(userId);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("updatedCount", updated);

            return JsonResponseHandler.success(
                    "All notifications marked as read.",
                    data);

        } catch (SQLException e) {
            e.printStackTrace();

            return serverError();
        }
    }

    // Clear all notifications
    public String clearNotifications(int userId) {

        try {
            int deleted =
                    notificationDAO.clearNotifications(userId);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("deletedCount", deleted);

            return JsonResponseHandler.success(
                    "Notifications cleared successfully.",
                    data);

        } catch (SQLException e) {
            e.printStackTrace();

            return serverError();
        }
    }

    // Convert Notification object into client-safe data
    private Map<String, Object> notificationToMap(
            Notification notification) {

        Map<String, Object> map = new LinkedHashMap<>();

        map.put("notificationId", notification.getNotificationId());
        map.put("userId", notification.getUserId());
        map.put("wishId", notification.getWishId());
        map.put("type", notification.getType());
        map.put("message", notification.getMessage());
        map.put("isRead", notification.isRead());

        map.put("createdAt",
                notification.getCreatedAt() == null
                        ? null
                        : notification.getCreatedAt().toString());

        return map;
    }

    private String serverError() {
        return JsonResponseHandler.error(
                "Something went wrong. Please try again.");
    }
}
