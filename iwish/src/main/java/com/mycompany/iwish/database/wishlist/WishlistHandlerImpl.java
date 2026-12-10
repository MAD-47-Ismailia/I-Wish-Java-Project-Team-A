/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.wishlist;

import com.mycompany.iwish.database.wishlist.WishlistDAO;
import com.mycompany.iwish.utils.JsonResponseHandler;
import java.sql.SQLException;
import com.mycompany.iwish.database.wishlist.WishlistHandler;

/**
 *
 * @author engmg
 */
public class WishlistHandlerImpl implements WishlistHandler {

    private final WishlistDAO wishlistDAO;

    public WishlistHandlerImpl() {
        this.wishlistDAO = new WishlistDAO();
    }

    @Override
    public String getMyWishlist(int userId) {
        try {
            return JsonResponseHandler.success(
                    "Wishlist retrieved successfully",
                    wishlistDAO.getMyWishlist(userId)
            );
        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error("Failed to retrieve wishlist");
        }
    }

    @Override
    public String getFriendWishlist(int userId, int friendId) {
        try {
            if (userId == friendId) {
                return JsonResponseHandler.error("Invalid friend ID");
            }

          /*  if (!friendshipDAO.areFriends(userId, friendId)) {
                return JsonResponse.error(
                        "You are not allowed to view this wishlist"
                );
            }*/

            return JsonResponseHandler.success(
                    "Friend wishlist retrieved successfully",
                    wishlistDAO.getFriendWishlist(userId, friendId)
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error(
                    "Failed to retrieve friend's wishlist"
            );
        }
    }

    @Override
    public String addWish(
            int userId,
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    ) {
        try {
            if (name == null || name.trim().isEmpty()) {
                return JsonResponseHandler.error("Product name is required");
            }

            if (price < 0) {
                return JsonResponseHandler.error("Invalid product price");
            }

            int wishId = wishlistDAO.addWish(
                    userId,
                    name.trim(),
                    description,
                    price,
                    imagePath,
                    productUrl
            );

            return JsonResponseHandler.success(
                    "Wish added successfully",
                    java.util.Collections.singletonMap("wishId", wishId)
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error("Failed to add wish");
        }
    }

    @Override
    public String updateWish(
            int userId,
            int wishId,
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    ) {
        try {
            if (name == null || name.trim().isEmpty()) {
                return JsonResponseHandler.error("Product name is required");
            }

            if (price < 0) {
                return JsonResponseHandler.error("Invalid product price");
            }

            boolean updated = wishlistDAO.updateWish(
                    userId,
                    wishId,
                    name.trim(),
                    description,
                    price,
                    imagePath,
                    productUrl
            );

            if (!updated) {
                return JsonResponseHandler.error(
                        "Wish not found or you are not its owner"
                );
            }

            return JsonResponseHandler.success(
                    "Wish updated successfully",
                    java.util.Collections.singletonMap("wishId", wishId)
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error("Failed to update wish");
        }
    }

    @Override
    public String deleteWish(int userId, int wishId) {
        try {
            boolean deleted = wishlistDAO.deleteWish(userId, wishId);

            if (!deleted) {
                return JsonResponseHandler.error(
                        "Wish not found or you are not its owner"
                );
            }

            return JsonResponseHandler.success(
                    "Wish deleted successfully",
                    java.util.Collections.singletonMap("wishId", wishId)
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error("Failed to delete wish");
        }
    }

    @Override
    public String searchMyWishlist(int userId, String keyword) {
        try {
            if (keyword == null) {
                keyword = "";
            }

            return JsonResponseHandler.success(
                    "Search completed successfully",
                    wishlistDAO.searchMyWishlist(userId, keyword.trim())
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error("Failed to search wishlist");
        }
    }
}