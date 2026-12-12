/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.chat;

/**
 *
 * @author ok
 */
public class GiftInfo {
    private int wishId;
    private int ownerId;
    private String ownerName;
    private String itemName;
    private int fundedPercent;
    private int friendsIn;
    private String itemImage;

    public int getWishId() {
        return this.wishId;
    }
    public int getOwnerId() {
        return this.ownerId;
    }
    public String getOwnerName() {
        return this.ownerName;
    }
    public String getItemName() {
        return this.itemName;
    }
    public int getFundedPercent() {
        return this.fundedPercent;
    }
    public int getFriendsIn() { 
        return this.friendsIn; 
    }
    public String getItemImage() {
        return this.itemImage;
    }
}
