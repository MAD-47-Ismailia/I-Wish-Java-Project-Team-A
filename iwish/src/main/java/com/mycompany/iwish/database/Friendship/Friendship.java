/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.Friendship;

/**
 *
 * @author COMPUMARTS
 */


import java.time.LocalDateTime;


public class Friendship {

    private int requesterId;
    private int receiverId;
    private String status;           
    private LocalDateTime createdAt;

    public Friendship() {}

    public Friendship(int requesterId, int receiverId, String status, LocalDateTime createdAt) {
        this.requesterId = requesterId;
        this.receiverId = receiverId;
        this.status = status;
        this.createdAt = createdAt;
    }

    public int getRequesterId() { return requesterId; }
    public void setRequesterId(int requesterId) { this.requesterId = requesterId; }

    public int getReceiverId() { return receiverId; }
    public void setReceiverId(int receiverId) { this.receiverId = receiverId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

   
    public int getOtherUserId(int myId) {
        return requesterId == myId ? receiverId : requesterId;
    }
}