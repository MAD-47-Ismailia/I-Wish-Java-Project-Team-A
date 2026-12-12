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
public class ChatMessage {

    private int messageId;
    private int conversationId;
    private int senderId;
    private String senderName;
    private String content;
    private LocalDateTime sentAt;
    private String senderProfilePicture;

    public ChatMessage() { }

    public int getMessageId() {
        return this.messageId;
    }
    public void setMessageId(int messageId) {
        this.messageId = messageId; 
    }

    public int getConversationId() {
        return this.conversationId;
    }
    public void setConversationId(int conversationId) {
        this.conversationId = conversationId;
    }

    public int getSenderId() {
        return this.senderId;
    }
    public void setSenderId(int senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return this.senderName;
    }
    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getContent() {
        return this.content;
    }
    public void setContent(String content) {
        this.content = content;
    }

    public LocalDateTime getSentAt() {
        return this.sentAt;
    }
    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }
    public void setSenderProfilePicture(String senderProfilePicture){
        this.senderProfilePicture = senderProfilePicture;
    }
}
