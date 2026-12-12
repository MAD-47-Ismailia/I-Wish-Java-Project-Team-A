/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.chat;

/**
 *
 * @author ok
 */
import com.mycompany.iwish.database.Friendship.Friendship;
import com.mycompany.iwish.database.Friendship.FriendshipDAO;

import com.mycompany.iwish.database.chat.ChatDAO;
import com.mycompany.iwish.database.chat.ChatMessage;
import com.mycompany.iwish.database.chat.ConversationSummary;
import com.mycompany.iwish.database.chat.GiftInfo;
import com.mycompany.iwish.utils.JsonResponseHandler;
import java.sql.SQLException;
import java.util.List;

/**
 * Chat logic: checks the rules, calls ChatDAO, and returns the answer as a JSON string.
 * ChatDAO only runs SQL; the rules (who may read, who may send) live here.
 * userId is the logged-in user (it will come from the session, never from the client).
 */
public class ChatHandler {

    private ChatDAO chatDAO = new ChatDAO();
    private final FriendshipDAO friendshipDAO = new FriendshipDAO();

    /* Sidebar. secret = false -> Friends tab, true -> Secret gifts tab. */
//    public String getConversations(int userId, boolean secret) {
//        try {
//            List<ConversationSummary> list = secret
//                    ? chatDAO.getGiftGroups(userId)
//                    : chatDAO.getDirectConversations(userId);
//            return JsonResponseHandler.success("Conversations loaded", list);
//        } catch (SQLException e) {
//            return serverError(e);
//        }
//    }
    public String getConversations(int userId, boolean secret) {
    try {
        if (!secret) {
            // makes sure every accepted friend has a direct conversation (does nothing if it exists)
            for (Friendship f : friendshipDAO.findAcceptedByUser(userId)) {
                chatDAO.ensureDirectConversation(userId, f.getOtherUserId(userId));
            }
        }
        List<ConversationSummary> list = secret
                ? chatDAO.getGiftGroups(userId)
                : chatDAO.getDirectConversations(userId);
        return JsonResponseHandler.success("Conversations loaded", list);
    } catch (SQLException e) {
        return serverError(e);
    }
}

    public String ensureSecretGiftConversation(int userId, int wishId) {
        try {
            return JsonResponseHandler.success(
                    "Secret Gift conversation ready",
                    chatDAO.ensureSecretGiftConversation(userId, wishId));
        } catch (IllegalArgumentException e) {
            return JsonResponseHandler.error(e.getMessage());
        } catch (SQLException e) {
            return serverError(e);
        }
    }

    /* Opening a chat: all its messages, oldest first. */
    public String getMessages(int userId, int conversationId) {
        try {
            if (!ensureConversationAccess(userId, conversationId)) {
                return JsonResponseHandler.error("You are not part of this conversation");
            }
            List<ChatMessage> list = chatDAO.getMessages(conversationId);
            return JsonResponseHandler.success("Messages loaded", list);
        } catch (IllegalArgumentException e) {
            return JsonResponseHandler.error(e.getMessage());
        } catch (SQLException e) {
            return serverError(e);
        }
    }

    /* Opening a gift group: Wish and participant summary for the chat header. */
    public String getGiftInfo(int userId, int conversationId) {
        try {
            if (!ensureConversationAccess(userId, conversationId)) {
                return JsonResponseHandler.error("You are not part of this conversation");
            }
            GiftInfo info = chatDAO.getGiftInfo(conversationId);
            if (info == null) {
                return JsonResponseHandler.error("This is not a gift group");
            }
            return JsonResponseHandler.success("Gift info loaded", info);
        } catch (IllegalArgumentException e) {
            return JsonResponseHandler.error(e.getMessage());
        } catch (SQLException e) {
            return serverError(e);
        }
    }

    /* Send. The saved message (with id and database time) comes back in "data". */
    public String sendMessage(int userId, int conversationId, String content) {
        try {
            String text = content == null ? "" : content.trim();
            if (text.isEmpty()) {
                return JsonResponseHandler.error("Message is empty");
            }
            if (!ensureConversationAccess(userId, conversationId)) {
                return JsonResponseHandler.error("You are not part of this conversation");
            }
            ChatMessage saved = chatDAO.sendMessage(conversationId, userId, text);
            return JsonResponseHandler.success("Message sent", saved);
        } catch (IllegalArgumentException e) {
            return JsonResponseHandler.error(e.getMessage());
        } catch (SQLException e) {
            return serverError(e);
        }
    }

    /** Secret groups require a current contribution, plus synchronized membership. */
    private boolean ensureConversationAccess(int userId, int conversationId) throws SQLException {
        Integer wishId = chatDAO.getSecretGiftWishId(conversationId);
        if (wishId != null) {
            ConversationSummary group = chatDAO.ensureSecretGiftConversation(userId, wishId);
            if (group.getConversationId() != conversationId) {
                return false;
            }
        }
        return chatDAO.isParticipant(conversationId, userId);
    }

    /* The real error goes to the server log, the user only sees a generic message. */
    private String serverError(SQLException e) {
        e.printStackTrace();
        return JsonResponseHandler.error("Server error, please try again");
    }
    
    public List<Integer> getPushRecipientIds(
        int conversationId,
        int senderId
) throws SQLException {

    List<Integer> recipients = new java.util.ArrayList<>();
    Integer secretWishId = chatDAO.getSecretGiftWishId(conversationId);

    for (int userId : chatDAO.getParticipantIds(conversationId)) {

        // Sender already receives the normal SEND_MESSAGE response.
        if (userId == senderId) {
            continue;
        }

        if (secretWishId != null
                && !chatDAO.isSecretGiftContributor(secretWishId, userId)) {
            continue;
        }

        recipients.add(userId);
    }

    return recipients;
}
}
