package com.mycompany.iwish.database.giftdelivery;

import java.sql.SQLException;
import java.util.List;

public class GiftDeliveryHandlerImpl implements GiftDeliveryHanlder {

    private final GiftDeliveryDAO dao;

    public GiftDeliveryHandlerImpl() {
        this(new GiftDeliveryDAO());
    }

    public GiftDeliveryHandlerImpl(GiftDeliveryDAO dao) {
        this.dao = dao;
    }

    @Override
    public int createDelivery(GiftDelivery delivery) throws SQLException {
        if (delivery == null) {
            throw new IllegalArgumentException("Delivery data is required.");
        }
        if (delivery.getUserId() <= 0 || delivery.getWishId() <= 0) {
            throw new IllegalArgumentException("Invalid userId or wishId.");
        }

        Integer wishOwnerId = dao.getWishOwnerId(delivery.getWishId());
        if (wishOwnerId == null) {
            throw new IllegalArgumentException("Wish does not exist.");
        }
        if (wishOwnerId == delivery.getUserId()) {
            throw new IllegalArgumentException("You cannot create a delivery for your own wish.");
        }
        if (dao.deliveryExistsForWish(delivery.getWishId())) {
            throw new IllegalArgumentException("A delivery already exists for this wish.");
        }

        return dao.createDelivery(delivery);
    }

    @Override
    public GiftDelivery getDeliveryById(int deliveryId) throws SQLException {
        validateId(deliveryId, "deliveryId");
        return dao.getDeliveryById(deliveryId);
    }

    @Override
    public GiftDelivery getDeliveryByWishId(int wishId) throws SQLException {
        validateId(wishId, "wishId");
        return dao.getDeliveryByWishId(wishId);
    }

    @Override
    public List<GiftDelivery> getDeliveriesByUser(int userId) throws SQLException {
        validateId(userId, "userId");
        return dao.getDeliveriesByUser(userId);
    }

    @Override
    public boolean updateDelivery(int deliveryId, int userId, String message, String videoPath) throws SQLException {
        validateId(deliveryId, "deliveryId");
        validateId(userId, "userId");

        GiftDelivery existing = dao.getDeliveryById(deliveryId);
        if (existing == null) {
            return false;
        }
        if (existing.getUserId() != userId) {
            throw new SecurityException("You are not allowed to update this delivery.");
        }

        return dao.updateDelivery(deliveryId, userId, message, videoPath);
    }

    @Override
    public boolean deleteDelivery(int deliveryId, int userId) throws SQLException {
        validateId(deliveryId, "deliveryId");
        validateId(userId, "userId");

        GiftDelivery existing = dao.getDeliveryById(deliveryId);
        if (existing == null) {
            return false;
        }
        if (existing.getUserId() != userId) {
            throw new SecurityException("You are not allowed to delete this delivery.");
        }

        return dao.deleteDelivery(deliveryId, userId);
    }

    private void validateId(int id, String field) {
        if (id <= 0) {
            throw new IllegalArgumentException(field + " must be greater than zero.");
        }
    }
}
