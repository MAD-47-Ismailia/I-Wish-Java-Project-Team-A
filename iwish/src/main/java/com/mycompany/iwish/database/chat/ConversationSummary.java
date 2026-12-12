/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.chat;

import java.time.LocalDateTime;

/**
 *
 * @author ok
 */
public class ConversationSummary {
    
    private int conversationId;
    private String type;            // DIRECT | GROUP
    private String displayName;     // friend's name, or "Sophie's birthday gift"
    private String title;           // GROUP: the group's title (chat header)
    private int otherUserId;        // DIRECT only
    private String otherFullName;   // DIRECT only (the client makes the initials)
    private String lastMessage;     // DIRECT only, null if no messages yet
    private LocalDateTime lastSentAt;
    private int wishId;             // GROUP only
    private String itemName;        // GROUP only
    private int friendsIn;          // GROUP only
    private int fundedPercent;      // GROUP only
    private String otherProfilePicture;

    public ConversationSummary() { }

    public int getConversationId() {
        return this.conversationId;
    }
    public void setConversationId(int conversationId) {
        this.conversationId = conversationId;
    }

    public String getType() {
        return this.type;
    }
    public void setType(String type) {
        this.type = type;
    }

    public String getDisplayName() {
        return this.displayName;
    }
    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getTitle() {
        return this.title;
    }
    public void setTitle(String title) {
        this.title = title;
    }

    public int getOtherUserId() {
        return this.otherUserId;
    }
    public void setOtherUserId(int otherUserId) {
        this.otherUserId = otherUserId;
    }

    public String getOtherFullName() {
        return this.otherFullName;
    }
    public void setOtherFullName(String otherFullName) {
        this.otherFullName = otherFullName;
    }

    public String getLastMessage() {
        return this.lastMessage;
    }
    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }

    public LocalDateTime getLastSentAt() { 
        return this.lastSentAt;
    }
    public void setLastSentAt(LocalDateTime lastSentAt) {
        this.lastSentAt = lastSentAt;
    }

    public int getWishId() {
        return this.wishId;
    }
    public void setWishId(int wishId) {
        this.wishId = wishId;
    }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public int getFriendsIn() {
        return this.friendsIn;
    }
    public void setFriendsIn(int friendsIn) {
        this.friendsIn = friendsIn;
    }

    public int getFundedPercent() {
        return this.fundedPercent;
    }
    public void setFundedPercent(int fundedPercent) {
        this.fundedPercent = fundedPercent;
    }
    public void setOtherProfilePicture(String otherProfilePicture){
        this.otherProfilePicture = otherProfilePicture;
    }
}
    
