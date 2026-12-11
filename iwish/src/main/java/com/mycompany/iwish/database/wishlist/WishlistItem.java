/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.wishlist;

import java.math.BigDecimal;

/**
 *
 * @author engmg
 */
public class WishlistItem {

    private int wishId;
    private int itemId;
    private String name;
    private String description;
    private double price;
    private String imagePath;
    private String productUrl;
    private String status;
    private boolean catalogItem;
    private boolean hasContributions;
    private boolean hasGiftDelivery;
    private Integer deliveryId;
    private String videoPath;

    // Will be populated only when retrieving a friend's wishlist.
    private BigDecimal totalContributions;

    public WishlistItem() {
    }

    public int getWishId() {
        return wishId;
    }

    public void setWishId(int wishId) {
        this.wishId = wishId;
    }

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getProductUrl() {
        return productUrl;
    }

    public void setProductUrl(String productUrl) {
        this.productUrl = productUrl;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isCatalogItem() {
        return catalogItem;
    }

    public void setCatalogItem(boolean catalogItem) {
        this.catalogItem = catalogItem;
    }

    public boolean hasContributions() {
        return hasContributions;
    }

    public void setHasContributions(boolean hasContributions) {
        this.hasContributions = hasContributions;
    }

    public boolean isHasGiftDelivery() {
        return hasGiftDelivery;
    }

    public void setHasGiftDelivery(boolean hasGiftDelivery) {
        this.hasGiftDelivery = hasGiftDelivery;
    }

    public Integer getDeliveryId() {
        return deliveryId;
    }

    public void setDeliveryId(Integer deliveryId) {
        this.deliveryId = deliveryId;
    }

    public String getVideoPath() {
        return videoPath;
    }

    public void setVideoPath(String videoPath) {
        this.videoPath = videoPath;
    }

    public BigDecimal getTotalContributions() {
        return totalContributions == null ? BigDecimal.ZERO : totalContributions;
    }

    public void setTotalContributions(BigDecimal totalContributions) {
        this.totalContributions = totalContributions;
    }
}
