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
import java.util.HashSet;
import java.util.Set;


public class ChatHandler {

    private ChatDAO chatDAO = new ChatDAO();
    private final FriendshipDAO friendshipDAO = new FriendshipDAO();


    public String getConversations(int userId, boolean secret) {
    try {
        Set<Integer> friendIds = friendIds(userId);

        if (!secret) {
            
            for (int friendId : friendIds) {
                chatDAO.ensureDirectConversation(userId, friendId);
            }
        }
        List<ConversationSummary> list = secret
                ? chatDAO.getGiftGroups(userId)
                : chatDAO.getDirectConversations(userId);

        if (!secret) {
            for (ConversationSummary c : list) {
                c.setCanMessage(friendIds.contains(c.getOtherUserId()));
            }
        }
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


    public String sendMessage(int userId, int conversationId, String content) {
    try {
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) {
            return JsonResponseHandler.error("Message is empty");
        }
        if (!ensureConversationAccess(userId, conversationId)) {
            return JsonResponseHandler.error("You are not part of this conversation");
        }

        if (chatDAO.getSecretGiftWishId(conversationId) == null) {
            Integer other = otherParticipantId(conversationId, userId);
            if (other == null || !friendIds(userId).contains(other)) {
                return JsonResponseHandler.error("You can't send messages because you are no longer friends.");
            }
        }

        ChatMessage saved = chatDAO.sendMessage(conversationId, userId, text);
        return JsonResponseHandler.success("Message sent", saved);
    } catch (IllegalArgumentException e) {
        return JsonResponseHandler.error(e.getMessage());
    } catch (SQLException e) {
        return serverError(e);
    }
}

   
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
    
    
    
   
private Set<Integer> friendIds(int userId) throws SQLException {
    Set<Integer> ids = new HashSet<>();
    for (Friendship f : friendshipDAO.findAcceptedByUser(userId)) {
        ids.add(f.getOtherUserId(userId));
    }
    return ids;
}


private Integer otherParticipantId(int conversationId, int userId) throws SQLException {
    for (int id : chatDAO.getParticipantIds(conversationId)) {
        if (id != userId) {
            return id;
        }
    }
    return null;
}
    
    
    
}
