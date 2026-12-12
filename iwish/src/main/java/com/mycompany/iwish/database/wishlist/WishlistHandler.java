/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.wishlist;

/**
 *
 * @author engmg
 */
public interface WishlistHandler {

    String getMyWishlist(int userId);

    String getFriendWishlist(int userId, int friendId);

    String getFriendWishReference(int userId, int wishId);

    String addWish(
            int userId,
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    );

    String addCatalogWish(int userId, int itemId);

    String updateWish(
            int userId,
            int wishId,
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    );

    String deleteWish(int userId, int wishId);

    String searchMyWishlist(int userId, String keyword);
}
