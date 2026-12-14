/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.wishlist;

import com.mycompany.iwish.utils.JsonResponseHandler;
import com.mycompany.iwish.database.Friendship.FriendshipDAO;
import com.mycompany.iwish.storage.FileCategory;
import com.mycompany.iwish.storage.FileStorageService;
import java.sql.SQLException;
import java.util.List;

/**
 *
 * @author engmg
 */
public class WishlistHandlerImpl implements WishlistHandler {

    private final WishlistDAO wishlistDAO;
    private final FriendshipDAO friendshipDAO;
    private final FileStorageService storageService;

    public WishlistHandlerImpl() {
        this(new WishlistDAO(), new FriendshipDAO(), FileStorageService.getInstance());
    }

    public WishlistHandlerImpl(
            WishlistDAO wishlistDAO,
            FriendshipDAO friendshipDAO,
            FileStorageService storageService
    ) {
        this.wishlistDAO = wishlistDAO;
        this.friendshipDAO = friendshipDAO;
        this.storageService = storageService;
    }

    @Override
    public String getMyWishlist(int userId) {
        try {
            List<WishlistItem> wishes = wishlistDAO.getMyWishlist(userId);
            String response = JsonResponseHandler.success("Wishlist retrieved successfully", wishes);
            return response;
        } catch (SQLException e) {
            return JsonResponseHandler.error("Failed to retrieve wishlist");
        } catch (RuntimeException e) {
            return JsonResponseHandler.error("Failed to retrieve wishlist");
        }
    }

    @Override
    public String getFriendWishlist(int userId, int friendId) {
        try {
            if (friendId <= 0 || userId == friendId || !friendshipDAO.areFriends(userId, friendId)) {
                return JsonResponseHandler.error("You are not allowed to view this wishlist.");
            }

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
    public String getFriendWishReference(int userId, int wishId) {
        if (userId <= 0 || wishId <= 0) {
            return JsonResponseHandler.error("A valid friend wish is required.");
        }
        try {
            WishlistDAO.FriendWishReference reference = wishlistDAO.getFriendWishReference(userId, wishId);
            if (reference == null) {
                int wishOwnerId = wishlistDAO.getWishOwnerId(wishId);
                if (wishOwnerId > 0 && wishOwnerId != userId
                        && !friendshipDAO.areFriends(userId, wishOwnerId)) {
                    return JsonResponseHandler.error(
                            "FRIENDSHIP_REQUIRED: You are no longer friends with this person.");
                }
                return JsonResponseHandler.error("This wish was not found in a friend's wishlist.");
            }
            return JsonResponseHandler.success("Friend wish found.", reference);
        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error("Failed to find the friend's wish.");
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

            String validatedImagePath = normalizeAndValidateImagePath(imagePath);
            String normalizedDescription = normalizeDescription(description);

            int wishId = wishlistDAO.addWish(
                    userId,
                    name.trim(),
                    normalizedDescription,
                    price,
                    validatedImagePath,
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
    public String addCatalogWish(int userId, int itemId) {
        try {
            if (itemId <= 0) {
                return JsonResponseHandler.error("Catalog item not found.");
            }
            int wishId = wishlistDAO.addCatalogWish(userId, itemId);
            if (wishId <= 0) {
                return JsonResponseHandler.error("Catalog item is unavailable or already in your wishlist.");
            }
            return JsonResponseHandler.success("Catalog item added to your wishlist.",
                    java.util.Collections.singletonMap("wishId", wishId));
        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error("Failed to add catalog item to wishlist.");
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
            if (!wishlistDAO.ownsWish(userId, wishId)) {
                return JsonResponseHandler.error("Wish not found or you are not its owner");
            }
            if (wishlistDAO.isCatalogWish(userId, wishId)) {
                return JsonResponseHandler.error("Catalog wishes cannot be edited.");
            }
            if (wishlistDAO.hasContributions(wishId)) {
                return JsonResponseHandler.error("A wish with contributions cannot be edited.");
            }
            if (name == null || name.trim().isEmpty()) {
                return JsonResponseHandler.error("Product name is required");
            }

            if (price < 0) {
                return JsonResponseHandler.error("Invalid product price");
            }

            String validatedImagePath = normalizeAndValidateImagePath(imagePath);
            String normalizedDescription = normalizeDescription(description);

            boolean updated = wishlistDAO.updateWish(
                    userId,
                    wishId,
                    name.trim(),
                    normalizedDescription,
                    price,
                    validatedImagePath,
                    productUrl
            );

            if (!updated) {
                return JsonResponseHandler.error(
                        "This wish can no longer be edited because its state changed."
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
            if (!wishlistDAO.ownsWish(userId, wishId)) {
                return JsonResponseHandler.error("Wish not found or you are not its owner");
            }
            if (wishlistDAO.hasContributions(wishId)) {
                return JsonResponseHandler.error("A wish with contributions cannot be deleted.");
            }
            boolean deleted = wishlistDAO.deleteWish(userId, wishId);

            if (!deleted) {
                return JsonResponseHandler.error(
                        "This wish can no longer be deleted because it has contributions."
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

    private String normalizeDescription(String description) {
        if (description == null || description.trim().isEmpty()) {
            return null;
        }
        return description.trim();
    }

    private String normalizeAndValidateImagePath(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) {
            return null;
        }
        String trimmed = imagePath.trim();
        if (trimmed.startsWith("/imgs/") || trimmed.startsWith("imgs/")) {
            return trimmed;
        }
        if (storageService.existsInCategory(trimmed, FileCategory.WISHLIST)) {
            return trimmed.replace('\\', '/');
        }
        throw new IllegalArgumentException("Invalid wishlist image path. Please upload the image first.");
    }
}
