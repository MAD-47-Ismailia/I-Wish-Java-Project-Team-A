/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.notifications;

/**
 *
 * @author ghadaabdelrahman
 */
import com.mycompany.iwish.storage.FileCategory;
import com.mycompany.iwish.storage.FileStorageService;
import com.mycompany.iwish.utils.JsonResponseHandler;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;

public class GiftRevealHandler {

    private final GiftRevealDAO giftRevealDAO;
    private final NotificationService notificationService;
    private final FileStorageService storageService;

    public GiftRevealHandler() {
        this(new GiftRevealDAO(), new NotificationService(), FileStorageService.getInstance());
    }

    public GiftRevealHandler(GiftRevealDAO giftRevealDAO, NotificationService notificationService) {
        this(giftRevealDAO, notificationService, FileStorageService.getInstance());
    }

    public GiftRevealHandler(
            GiftRevealDAO giftRevealDAO,
            NotificationService notificationService,
            FileStorageService storageService
    ) {
        this.giftRevealDAO = giftRevealDAO;
        this.notificationService = notificationService;
        this.storageService = storageService;
    }

    // Gift This: a contributor sends the gift video and message
    public String giftThis(int userId, int wishId, String message, String videoPath) {
        String msg = message == null ? "" : message.trim();
        String video = videoPath == null ? "" : videoPath.trim().replace('\\', '/');

        if (msg.isEmpty()) {
            return JsonResponseHandler.error("Please write a message for the gift.");
        }
        if (video.isEmpty()) {
            return JsonResponseHandler.error("Please add a video for the gift.");
        }
        if (!storageService.existsInCategory(video, FileCategory.GIFT_VIDEO)) {
            return JsonResponseHandler.error("Invalid gift video path. Please upload the video first.");
        }

        try {
            GiftRevealDAO.WishInfo wish = giftRevealDAO.findWish(wishId);
            if (wish == null) {
                return JsonResponseHandler.error("Wish does not exist.");
            }
            if (wish.ownerId == userId) {
                return JsonResponseHandler.error("You cannot send a gift for your own wish.");
            }
            if (!giftRevealDAO.areAcceptedFriends(userId, wish.ownerId)) {
                return JsonResponseHandler.error("You can deliver a gift only for an accepted friend's wish.");
            }
            if (giftRevealDAO.hasDelivery(wishId)) {
                return JsonResponseHandler.error("A gift has already been delivered for this wish.");
            }
            if (!giftRevealDAO.hasContributed(userId, wishId)) {
                return JsonResponseHandler.error("Only a contributor can press Gift This.");
            }

            // The wish must be fully funded before the gift can be sent
            BigDecimal total = giftRevealDAO.getTotalContributed(wishId);
            if (total.compareTo(wish.price) < 0) {
                return JsonResponseHandler.error("The wish is not fully funded yet.");
            }

            // Save the gift. The UNIQUE constraint stops a second gift for the same wish.
            int deliveryId;
            try {
                deliveryId = giftRevealDAO.insertDelivery(userId, wishId, msg, video);
            } catch (SQLIntegrityConstraintViolationException e) {
                return JsonResponseHandler.error("A gift has already been delivered for this wish.");
            }

            // The gift is saved. Notifications run after this, so a failure will not undo it.
            sendGiftNotifications(userId, wishId, wish.ownerId, wish.itemName);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("deliveryId", deliveryId);

            return JsonResponseHandler.success("Gift delivered successfully.", data);

        } catch (SQLException e) {
            e.printStackTrace();
            return serverError();
        }
    }

    // Gift Reveal: only the wish owner can open it
    public String getGiftReveal(int userId, int wishId) {
        try {
            GiftRevealDAO.WishInfo wish = giftRevealDAO.findWish(wishId);
            if (wish == null) {
                return JsonResponseHandler.error("Wish does not exist.");
            }
            if (wish.ownerId != userId) {
                return JsonResponseHandler.error("Only the wish owner can open this gift reveal.");
            }

            GiftRevealDAO.DeliveryInfo delivery = giftRevealDAO.findDelivery(wishId);
            if (delivery == null) {
                return JsonResponseHandler.error("This gift has not been delivered yet.");
            }

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("wishId", wishId);
            data.put("itemName", wish.itemName);
            data.put("price", wish.price);
            data.put("imagePath", wish.imagePath);
            data.put("deliveredBy", delivery.delivererName);
            data.put("message", delivery.message);
            data.put("videoPath", delivery.videoPath);
            data.put("contributors", giftRevealDAO.getContributorNames(wishId));

            return JsonResponseHandler.success("Gift reveal loaded.", data);

        } catch (SQLException e) {
            e.printStackTrace();
            return serverError();
        }
    }

    // Send the owner a "gift ready" notice and the other contributors a "gift complete" notice.
    // The person who sent the gift does not get the "gift complete" notice.
    private void sendGiftNotifications(int delivererId, int wishId, int ownerId, String itemName) {
        try {
            String delivererName = giftRevealDAO.getUserName(delivererId);

            notificationService.create(
                    ownerId,
                    wishId,
                    NotificationType.GIFT_READY,
                    "Your gift for '" + itemName + "' is ready. Sent by " + delivererName + ".");

            for (int contributorId : giftRevealDAO.getContributorIds(wishId)) {
                if (contributorId == delivererId) {
                    continue;
                }
                notificationService.create(
                        contributorId,
                        wishId,
                        NotificationType.GIFT_COMPLETE,
                        "The gift for '" + itemName + "' is complete.");
            }

        } catch (SQLException e) {
            System.out.println("Could not send gift notifications: " + e.getMessage());
        }
    }

    private String serverError() {
        return JsonResponseHandler.error("Something went wrong. Please try again.");
    }
}
