/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.wishlist.interfaces;

/**
 *
 * @author engmg
 */
public interface WishlistService {
    String getMyWishlist(int userId);

//    String getFriends(int userId);

    String getFriendWishlist(int userId, int friendId);

    String addWish(
            int userId,
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    );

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
