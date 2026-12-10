package com.mycompany.iwish.server;

import com.google.gson.JsonParseException;
import com.mycompany.iwish.database.Friendship.FriendHandler;
import com.mycompany.iwish.database.contributions.ContributionHandler;
import com.mycompany.iwish.database.contributions.ContributionHandlerImpl;
import com.mycompany.iwish.database.notifications.GiftRevealHandler;
import com.mycompany.iwish.database.notifications.NotificationHandler;
import com.mycompany.iwish.utils.JsonResponseHandler;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class RequestRouter {

    // Notifications
    private final NotificationHandler notificationHandler = new NotificationHandler();

    // Friends (also creates friend request notifications)
    private final FriendHandler friendHandler = new FriendHandler();

    // Contributions
    private final ContributionHandler contributionHandler = new ContributionHandlerImpl();

    // Gift This and Gift Reveal
    private final GiftRevealHandler giftRevealHandler = new GiftRevealHandler();

    // Takes one JSON request line and returns one JSON response line
    public String route(String line) {
        try {
            Request request = Request.parse(line);
            return dispatch(request);

        } catch (JsonParseException e) {
            return JsonResponseHandler.error("Invalid request format.");

        } catch (IllegalArgumentException | IllegalStateException e) {
            // Business errors from handlers (for example "Wish does not exist")
            return JsonResponseHandler.error(e.getMessage());

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error("Something went wrong. Please try again.");
        }
    }

    // Send the request to the right handler based on its action
    private String dispatch(Request request) throws SQLException {
        switch (request.getAction()) {

            // Notifications
            case "GET_NOTIFICATIONS":
                return notificationHandler.getNotifications(request.getUserId());

            case "GET_UNREAD_COUNT":
                return notificationHandler.getUnreadCount(request.getUserId());

            case "MARK_NOTIFICATION_READ":
                return notificationHandler.markAsRead(
                        request.getUserId(),
                        request.getInt("notificationId"));

            case "MARK_ALL_NOTIFICATIONS_READ":
                return notificationHandler.markAllAsRead(request.getUserId());

            case "CLEAR_NOTIFICATIONS":
                return notificationHandler.clearNotifications(request.getUserId());

            // Friends
            case "SEND_FRIEND_REQUEST":
                return friendHandler.sendRequest(
                        request.getUserId(),
                        request.getString("email"));

            // Contributions
            case "ADD_CONTRIBUTION":
                return addContribution(request);

            case "UPDATE_CONTRIBUTION":
                return updateContribution(request);

            case "DELETE_CONTRIBUTION":
                return deleteContribution(request);

            case "GET_CONTRIBUTIONS_BY_WISH":
                return getContributionsByWish(request);

            case "GET_MY_CONTRIBUTIONS":
                return getMyContributions(request);

            // Gifts
            case "GIFT_THIS":
                return giftRevealHandler.giftThis(
                        request.getUserId(),
                        request.getInt("wishId"),
                        request.getString("message"),
                        request.getString("videoPath"));

            case "GET_GIFT_REVEAL":
                return giftRevealHandler.getGiftReveal(
                        request.getUserId(),
                        request.getInt("wishId"));

            default:
                return JsonResponseHandler.error("Unknown action: " + request.getAction());
        }
    }

    // ---------- Contribution helpers ----------

    private String addContribution(Request request) throws SQLException {
        int contributionId = contributionHandler.addContribution(
                request.getUserId(),
                request.getInt("wishId"),
                new BigDecimal(request.getString("amount")));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("contributionId", contributionId);

        return JsonResponseHandler.success("Contribution added.", data);
    }

    private String updateContribution(Request request) throws SQLException {
        boolean updated = contributionHandler.updateContribution(
                request.getUserId(),
                request.getInt("contributionId"),
                new BigDecimal(request.getString("amount")));

        return updated
                ? JsonResponseHandler.success("Contribution updated.", null)
                : JsonResponseHandler.error("Contribution not found.");
    }

    private String deleteContribution(Request request) throws SQLException {
        boolean deleted = contributionHandler.deleteContribution(
                request.getUserId(),
                request.getInt("contributionId"));

        return deleted
                ? JsonResponseHandler.success("Contribution deleted.", null)
                : JsonResponseHandler.error("Contribution not found.");
    }

    private String getContributionsByWish(Request request) throws SQLException {
        return JsonResponseHandler.success(
                "Contributions loaded.",
                contributionHandler.getContributionsByWish(
                        request.getUserId(),
                        request.getInt("wishId")));
    }

    private String getMyContributions(Request request) throws SQLException {
        return JsonResponseHandler.success(
                "Contributions loaded.",
                contributionHandler.getMyContributions(request.getUserId()));
    }
}