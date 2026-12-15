/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.chat;

import java.time.LocalDateTime;

/**
 *
 * @author ok
 */
public class ConversationSummary {
    private int conversationId;
    private String type;
    private String displayName;
    private String title;
    private int otherUserId;
    private String otherFullName;
    private String lastMessage;
    private LocalDateTime lastSentAt;
    private int wishId;
    private String itemName;
    private int friendsIn;
    private int fundedPercent;
    private String otherProfilePicture;
    private boolean canMessage = true;
    
    
    public boolean isCanMessage() {
        return this.canMessage;
    }

    public int getConversationId() {
        return conversationId;
    }
    public String getType() {
        return this.type;
    }
    public String getDisplayName() {
        return this.displayName;
    }
    public String getTitle() {
        return this.title;
    }
    public int getOtherUserId() {
        return this.otherUserId;
    }
    public String getOtherFullName() {
        return this.otherFullName;
    }
    public String getLastMessage() {
        return this.lastMessage;
    }
    public LocalDateTime getLastSentAt() {
        return this.lastSentAt;
    }
    public int getWishId() {
        return this.wishId;
    }
    public String getItemName() {
        return this.itemName;
    }
    public int getFriendsIn() {
        return this.friendsIn;
    }
    public int getFundedPercent() {
        return this.fundedPercent;
    }

    public boolean isSecretGroup() {
        return "GROUP".equals(type);
    }

    // the screen updates these when a message is sent or arrives
    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }
    public void setLastSentAt(LocalDateTime lastSentAt) {
        this.lastSentAt = lastSentAt;
    }
    public String getOtherProfilePicture() {
        return this.otherProfilePicture;
    }
}
