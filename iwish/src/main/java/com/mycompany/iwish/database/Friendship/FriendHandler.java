/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.Friendship;

/**
 *
 * @author COMPUMARTS
 */
import com.mycompany.iwish.database.chat.ChatDAO;
import com.mycompany.iwish.utils.JsonResponseHandler;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.mycompany.iwish.database.notifications.NotificationService;
import com.mycompany.iwish.database.notifications.NotificationType;

public class FriendHandler {
    private final FriendshipDAO friendshipDAO;
    private final ChatDAO chatDAO;

    // Creates notifications (friend request, etc.)
    private final NotificationService notificationService = new NotificationService();

    public FriendHandler() {
        this(new FriendshipDAO(), new ChatDAO());
    }

    public FriendHandler(FriendshipDAO friendshipDAO) {
        this(friendshipDAO, new ChatDAO());
    }

    public FriendHandler(FriendshipDAO friendshipDAO, ChatDAO chatDAO) {
        this.friendshipDAO = friendshipDAO;
        this.chatDAO = chatDAO;
    }

//    private final FriendshipDAO friendshipDAO;
//
//    // Creates notifications (friend request, etc.)
//    private final NotificationService notificationService = new NotificationService();
//
//    public FriendHandler() {
//        this(new FriendshipDAO());
//    }
//
//    public FriendHandler(FriendshipDAO friendshipDAO) {
//        this.friendshipDAO = friendshipDAO;
//    }

    // friends page

    public String getFriendsPage(int myId) {
        try {
            List<Map<String, Object>> friends = new ArrayList<>();
            for (Friendship f : friendshipDAO.findAcceptedByUser(myId)) {
                friends.add(friendToMap(f, f.getOtherUserId(myId)));
            }
            List<Map<String, Object>> requests = new ArrayList<>();
            for (Friendship f : friendshipDAO.findPendingForReceiver(myId)) {
                requests.add(friendToMap(f, f.getRequesterId()));
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("friends", friends);
            data.put("requests", requests);
            return JsonResponseHandler.success("Friends loaded.", data);
        } catch (SQLException e) {
            e.printStackTrace();
            return serverError();
        }
    }

    // actions

    public String sendRequest(int myId, String email) {
        String mail = email == null ? "" : email.trim().toLowerCase();
        if (mail.isEmpty()) {
            return JsonResponseHandler.error("Please enter an email address.");
        }
        try {
            int friendId = friendshipDAO.findUserIdByEmail(mail);
            if (friendId == -1) {
                return JsonResponseHandler.error("No user with this email.");
            }
            if (friendId == myId) {
                return JsonResponseHandler.error("You can't add yourself.");
            }
            if (friendshipDAO.existsBetween(myId, friendId)) {
                return alreadyExists();
            }
            if (!friendshipDAO.insert(new Friendship(myId, friendId, "PENDING", null))) {
                return serverError();
            }

            // Notify the receiver about the new request.
            // The request is already saved, so a notification failure does not cancel it.
            String senderName = friendshipDAO.getUserName(myId);
            notificationService.create(
                    friendId,
                    null,
                    NotificationType.FRIEND_REQUEST,
                    senderName + " sent you a friend request.");

            return JsonResponseHandler.success("Request sent.", null);
        } catch (SQLIntegrityConstraintViolationException e) {
            return alreadyExists();
        } catch (SQLException e) {
            e.printStackTrace();
            return serverError();
        }
    }

//    public String accept(int myId, int requesterId) {
//        try {
//            return result(friendshipDAO.updateStatus(requesterId, myId, "ACCEPTED"), "Request accepted.");
//        } catch (SQLException e) {
//            e.printStackTrace();
//            return serverError();
//        }
//    }
        public String accept(int myId, int requesterId) {
        try {
            if (!friendshipDAO.updateStatus(requesterId, myId, "ACCEPTED")) {
                return JsonResponseHandler.error("Request not found.");
            }
            chatDAO.ensureDirectConversation(myId, requesterId);
            return JsonResponseHandler.success("Request accepted.", null);
        } catch (SQLException e) {
            e.printStackTrace();
            return serverError();
        }
    }

    public String decline(int myId, int requesterId) {
        try {
            return result(friendshipDAO.delete(requesterId, myId), "Request declined.");
        } catch (SQLException e) {
            e.printStackTrace();
            return serverError();
        }
    }

    public String removeFriend(int myId, int friendId) {
        try {
            boolean removed = friendshipDAO.delete(myId, friendId)
                    || friendshipDAO.delete(friendId, myId);
            return result(removed, "Friend removed.");
        } catch (SQLException e) {
            e.printStackTrace();
            return serverError();
        }
    }

    // helpers

    private Map<String, Object> friendToMap(Friendship f, int userId) throws SQLException {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("userId", userId);
        map.put("fullName", friendshipDAO.getUserName(userId));
        map.put("profilePicture", friendshipDAO.getUserProfilePicture(userId));
        map.put("wishesCount", friendshipDAO.countWishes(userId));
        map.put("createdAt", f.getCreatedAt() == null ? null : f.getCreatedAt().toString());
        return map;
    }

    private String result(boolean ok, String message) {
        return ok ? JsonResponseHandler.success(message, null)
                  : JsonResponseHandler.error("Request not found.");
    }

    private String alreadyExists() {
        return JsonResponseHandler.error("Already friends or request pending.");
    }

    private String serverError() {
        return JsonResponseHandler.error("Something went wrong. Please try again.");
    }
}