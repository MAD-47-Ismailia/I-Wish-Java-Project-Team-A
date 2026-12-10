package com.mycompany.iwish.database.giftdelivery;

import java.sql.SQLException;
import java.util.List;

public interface GiftDeliveryHanlder {

    int createDelivery(GiftDelivery delivery) throws SQLException;

    GiftDelivery getDeliveryById(int deliveryId) throws SQLException;

    GiftDelivery getDeliveryByWishId(int wishId) throws SQLException;

    List<GiftDelivery> getDeliveriesByUser(int userId) throws SQLException;

    boolean updateDelivery(int deliveryId, int userId, String message, String videoPath) throws SQLException;

    boolean deleteDelivery(int deliveryId, int userId) throws SQLException;
}
