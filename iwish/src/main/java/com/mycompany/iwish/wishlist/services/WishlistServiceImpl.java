/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.wishlist.services;

import com.mycompany.iwish.wishlist.dao.WishlistDAO;
import com.mycompany.iwish.wishlist.interfaces.WishlistService;
import com.mycompany.iwish.wishlist.utils.JsonResponse;
import java.sql.SQLException;

/**
 *
 * @author engmg
 */
public class WishlistServiceImpl implements WishlistService {

    private final WishlistDAO wishlistDAO;

    public WishlistServiceImpl() {
        this.wishlistDAO = new WishlistDAO();
    }

    @Override
    public String getMyWishlist(int userId) {
        try {
            return JsonResponse.success(
                    "Wishlist retrieved successfully",
                    wishlistDAO.getMyWishlist(userId)
            );
        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponse.error("Failed to retrieve wishlist");
        }
    }

    @Override
    public String getFriendWishlist(int userId, int friendId) {
        try {
            if (userId == friendId) {
                return JsonResponse.error("Invalid friend ID");
            }

          /*  if (!friendshipDAO.areFriends(userId, friendId)) {
                return JsonResponse.error(
                        "You are not allowed to view this wishlist"
                );
            }*/

            return JsonResponse.success(
                    "Friend wishlist retrieved successfully",
                    wishlistDAO.getFriendWishlist(userId, friendId)
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponse.error(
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
                return JsonResponse.error("Product name is required");
            }

            if (price < 0) {
                return JsonResponse.error("Invalid product price");
            }

            int wishId = wishlistDAO.addWish(
                    userId,
                    name.trim(),
                    description,
                    price,
                    imagePath,
                    productUrl
            );

            return JsonResponse.success(
                    "Wish added successfully",
                    java.util.Collections.singletonMap("wishId", wishId)
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponse.error("Failed to add wish");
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
                return JsonResponse.error("Product name is required");
            }

            if (price < 0) {
                return JsonResponse.error("Invalid product price");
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
                return JsonResponse.error(
                        "Wish not found or you are not its owner"
                );
            }

            return JsonResponse.success(
                    "Wish updated successfully",
                    java.util.Collections.singletonMap("wishId", wishId)
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponse.error("Failed to update wish");
        }
    }

    @Override
    public String deleteWish(int userId, int wishId) {
        try {
            boolean deleted = wishlistDAO.deleteWish(userId, wishId);

            if (!deleted) {
                return JsonResponse.error(
                        "Wish not found or you are not its owner"
                );
            }

            return JsonResponse.success(
                    "Wish deleted successfully",
                    java.util.Collections.singletonMap("wishId", wishId)
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponse.error("Failed to delete wish");
        }
    }

    @Override
    public String searchMyWishlist(int userId, String keyword) {
        try {
            if (keyword == null) {
                keyword = "";
            }

            return JsonResponse.success(
                    "Search completed successfully",
                    wishlistDAO.searchMyWishlist(userId, keyword.trim())
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponse.error("Failed to search wishlist");
        }
    }
}