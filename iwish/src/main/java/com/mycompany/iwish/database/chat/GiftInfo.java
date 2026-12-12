/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.chat;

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

    public GiftInfo() { }

    public int getWishId() {
        return this.wishId;
    }
    public void setWishId(int wishId) {
        this.wishId = wishId;
    }

    public int getOwnerId() {
        return this.ownerId;
    }
    public void setOwnerId(int ownerId) {
        this.ownerId = ownerId;
    }

    public String getOwnerName() {
        return this.ownerName;
    }
    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getItemName() {
        return this.itemName;
    }
    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public int getFundedPercent() {
        return this.fundedPercent;
    }
    public void setFundedPercent(int fundedPercent) {
        this.fundedPercent = fundedPercent;
    }

    public int getFriendsIn() {
        return this.friendsIn;
    }
    public void setFriendsIn(int friendsIn) {
        this.friendsIn = friendsIn;
    }
    public void setItemImage(String itemImage) {
        this.itemImage = itemImage;
    }
    
}
