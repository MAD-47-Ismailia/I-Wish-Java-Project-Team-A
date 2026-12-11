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

    /* Opening a chat: all its messages, oldest first. */
    public String getMessages(int userId, int conversationId) {
        try {
            if (!chatDAO.isParticipant(conversationId, userId)) {
                return JsonResponseHandler.error("You are not part of this conversation");
            }
            List<ChatMessage> list = chatDAO.getMessages(conversationId);
            return JsonResponseHandler.success("Messages loaded", list);
        } catch (SQLException e) {
            return serverError(e);
        }
    }

    /* Opening a gift group: data for the gift card and the "hidden from" notice. */
    public String getGiftInfo(int userId, int conversationId) {
        try {
            if (!chatDAO.isParticipant(conversationId, userId)) {
                return JsonResponseHandler.error("You are not part of this conversation");
            }
            GiftInfo info = chatDAO.getGiftInfo(conversationId);
            if (info == null) {
                return JsonResponseHandler.error("This is not a gift group");
            }
            return JsonResponseHandler.success("Gift info loaded", info);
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
            if (!chatDAO.isParticipant(conversationId, userId)) {
                return JsonResponseHandler.error("You are not part of this conversation");
            }
            if (chatDAO.isGiftOwner(conversationId, userId)) {
                // the gift owner must never write in their own surprise group
                return JsonResponseHandler.error("You can't write in this conversation");
            }
            ChatMessage saved = chatDAO.sendMessage(conversationId, userId, text);
            return JsonResponseHandler.success("Message sent", saved);
        } catch (SQLException e) {
            return serverError(e);
        }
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

    for (int userId : chatDAO.getParticipantIds(conversationId)) {

        // Sender already receives the normal SEND_MESSAGE response.
        if (userId == senderId) {
            continue;
        }

        // Never expose secret gift conversations to the gift owner.
        if (chatDAO.isGiftOwner(conversationId, userId)) {
            continue;
        }

        recipients.add(userId);
    }

    return recipients;
}
}
