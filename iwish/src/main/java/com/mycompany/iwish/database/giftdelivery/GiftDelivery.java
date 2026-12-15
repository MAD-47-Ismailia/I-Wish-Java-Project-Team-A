package com.mycompany.iwish.database.giftdelivery;

public class GiftDelivery {

    private int deliveryId;
    private int userId;
    private int wishId;
    private String message;
    private String videoPath;

    public GiftDelivery() {
    }

    public GiftDelivery(int deliveryId, int userId, int wishId, String message, String videoPath) {
        this.deliveryId = deliveryId;
        this.userId = userId;
        this.wishId = wishId;
        this.message = message;
        this.videoPath = videoPath;
    }

    public GiftDelivery(int userId, int wishId, String message, String videoPath) {
        this(0, userId, wishId, message, videoPath);
    }

    public int getDeliveryId() {
        return deliveryId;
    }

    public void setDeliveryId(int deliveryId) {
        this.deliveryId = deliveryId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getWishId() {
        return wishId;
    }

    public void setWishId(int wishId) {
        this.wishId = wishId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getVideoPath() {
        return videoPath;
    }

    public void setVideoPath(String videoPath) {
        this.videoPath = videoPath;
    }
}
