/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.wishlist;

import com.mycompany.iwish.database.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author engmg
 */
public class WishlistDAO {

    public static final class FriendWishReference {
        public final int userId;
        public final String fullName;
        public final String profilePicture;
        public final WishlistItem wish;

        public FriendWishReference(int userId, String fullName, String profilePicture, WishlistItem wish) {
            this.userId = userId;
            this.fullName = fullName;
            this.profilePicture = profilePicture;
            this.wish = wish;
        }
    }

    /** Returns one wish and its owner only when it belongs to an accepted friend. */
    public FriendWishReference getFriendWishReference(int viewerId, int wishId) throws SQLException {
        String sql = "SELECT w.user_id, u.full_name, u.profile_picture, "
                + "w.wish_id, w.status, i.item_id, i.name, i.description, i.price, "
                + "i.image_path, i.product_url, (i.created_by IS NULL) AS catalog_item, "
                + "EXISTS (SELECT 1 FROM Contributions cx WHERE cx.wish_id = w.wish_id) AS has_contributions, "
                + "EXISTS (SELECT 1 FROM Gift_Deliveries gd WHERE gd.wish_id = w.wish_id) AS has_gift_delivery, "
                + "COALESCE(c.total_contributions, 0) AS total_contributions "
                + "FROM Wishes w "
                + "JOIN Items i ON i.item_id = w.item_id "
                + "JOIN Users u ON u.user_id = w.user_id "
                + "LEFT JOIN (SELECT wish_id, SUM(amount) AS total_contributions "
                + "FROM Contributions GROUP BY wish_id) c ON c.wish_id = w.wish_id "
                + "WHERE w.wish_id = ? AND w.user_id <> ? "
                + "AND EXISTS (SELECT 1 FROM Friendships f WHERE f.status = 'ACCEPTED' "
                + "AND ((f.requester_id = ? AND f.receiver_id = w.user_id) "
                + "OR (f.requester_id = w.user_id AND f.receiver_id = ?)))";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            stmt.setInt(2, viewerId);
            stmt.setInt(3, viewerId);
            stmt.setInt(4, viewerId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new FriendWishReference(rs.getInt("user_id"), rs.getString("full_name"),
                        rs.getString("profile_picture"), mapWishlistItem(rs, true, false));
            }
        }
    }

    /** Returns the owner of a wish even when the viewer is no longer friends with them. */
    public int getWishOwnerId(int wishId) throws SQLException {
        String sql = "SELECT user_id FROM Wishes WHERE wish_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt("user_id") : 0;
            }
        }
    }

    public boolean ownsWish(int userId, int wishId) throws SQLException {
        String sql = "SELECT 1 FROM Wishes WHERE wish_id = ? AND user_id = ?";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            stmt.setInt(2, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isCatalogWish(int userId, int wishId) throws SQLException {
        String sql = "SELECT 1 FROM Wishes w JOIN Items i ON i.item_id = w.item_id "
                + "WHERE w.wish_id = ? AND w.user_id = ? AND i.created_by IS NULL";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            stmt.setInt(2, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean hasContributions(int wishId) throws SQLException {
        String sql = "SELECT 1 FROM Contributions WHERE wish_id = ? LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, wishId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Get all wishes belonging to the current user.
    // Contribution totals are omitted here; record existence is returned separately.
    public List<WishlistItem> getMyWishlist(int userId)
            throws SQLException {

        String sql
                = "SELECT w.wish_id, w.status, "
                + "i.item_id, i.name, i.description, i.price, "
                + "i.image_path, i.product_url, (i.created_by IS NULL) AS catalog_item, "
                + "EXISTS (SELECT 1 FROM Contributions cx WHERE cx.wish_id = w.wish_id) AS has_contributions, "
                + "(g.delivery_id IS NOT NULL) AS has_gift_delivery, g.delivery_id, g.video_path "
                + "FROM Wishes w "
                + "JOIN Items i ON w.item_id = i.item_id "
                + "LEFT JOIN Gift_Deliveries g ON g.wish_id = w.wish_id "
                + "WHERE w.user_id = ? "
                + "ORDER BY w.wish_id DESC";

        List<WishlistItem> items = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapWishlistItem(rs, false, true));
                }
            }
        }

        return items;
    }

    // Get a friend's wishlist only if both users are accepted friends.
    // Includes the total contributions for each wish.
    public List<WishlistItem> getFriendWishlist(
            int userId, int friendId) throws SQLException {

        String sql
                = "SELECT w.wish_id, w.status, "
                + "i.item_id, i.name, i.description, i.price, "
                + "i.image_path, i.product_url, "
                + "(i.created_by IS NULL) AS catalog_item, "
                + "EXISTS (SELECT 1 FROM Contributions cx WHERE cx.wish_id = w.wish_id) AS has_contributions, "
                + "EXISTS (SELECT 1 FROM Gift_Deliveries gd WHERE gd.wish_id = w.wish_id) AS has_gift_delivery, "
                + "COALESCE(c.total_contributions, 0) AS total_contributions "
                + "FROM Wishes w "
                + "JOIN Items i ON w.item_id = i.item_id "
                + "LEFT JOIN ("
                + "   SELECT wish_id, SUM(amount) AS total_contributions "
                + "   FROM Contributions "
                + "   GROUP BY wish_id "
                + ") c ON w.wish_id = c.wish_id "
                + "WHERE w.user_id = ? "
                + "AND EXISTS ("
                + "   SELECT 1 FROM Friendships f "
                + "   WHERE f.status = 'ACCEPTED' "
                + "   AND ((f.requester_id = ? AND f.receiver_id = ?) "
                + "   OR (f.requester_id = ? AND f.receiver_id = ?))"
                + ") "
                + "ORDER BY w.wish_id DESC";

        List<WishlistItem> items = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, friendId);
            stmt.setInt(2, userId);
            stmt.setInt(3, friendId);
            stmt.setInt(4, friendId);
            stmt.setInt(5, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapWishlistItem(rs, true, false));
                }
            }
        }

        return items;
    }

    // Add a new item and its wish in one transaction.
    public int addWish(
            int userId,
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    ) throws SQLException {

        String insertItem
                = "INSERT INTO Items "
                + "(created_by, name, description, price, image_path, product_url) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        String insertWish
                = "INSERT INTO Wishes (user_id, item_id) VALUES (?, ?)";

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                int itemId;

                try (PreparedStatement stmt = con.prepareStatement(
                        insertItem, Statement.RETURN_GENERATED_KEYS)) {

                    stmt.setInt(1, userId);
                    stmt.setString(2, name);
                    stmt.setString(3, description);
                    stmt.setDouble(4, price);
                    stmt.setString(5, imagePath);
                    stmt.setString(6, productUrl);

                    stmt.executeUpdate();

                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Item ID not generated");
                        }

                        itemId = keys.getInt(1);
                    }
                }

                int wishId;

                try (PreparedStatement stmt = con.prepareStatement(
                        insertWish, Statement.RETURN_GENERATED_KEYS)) {

                    stmt.setInt(1, userId);
                    stmt.setInt(2, itemId);

                    stmt.executeUpdate();

                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Wish ID not generated");
                        }

                        wishId = keys.getInt(1);
                    }
                }

                con.commit();
                return wishId;

            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    /**
     * Adds a Wish that references an existing Admin catalog Item.
     */
    public int addCatalogWish(int userId, int itemId) throws SQLException {
        String sql = "INSERT INTO Wishes (user_id, item_id) "
                + "SELECT ?, i.item_id FROM Items i "
                + "WHERE i.item_id = ? AND i.created_by IS NULL "
                + "AND NOT EXISTS (SELECT 1 FROM Wishes existing "
                + "WHERE existing.user_id = ? AND existing.item_id = i.item_id)";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, itemId);
            stmt.setInt(3, userId);
            if (stmt.executeUpdate() == 0) {
                return 0;
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    // Update an existing wish and its item.
    public boolean updateWish(
            int userId,
            int wishId,
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    ) throws SQLException {

        String sql
                = "UPDATE Items i "
                + "JOIN Wishes w ON w.item_id = i.item_id "
                + "SET i.name = ?, i.description = ?, i.price = ?, "
                + "i.image_path = ?, i.product_url = ? "
                + "WHERE w.wish_id = ? AND w.user_id = ? AND i.created_by = ? "
                + "AND NOT EXISTS (SELECT 1 FROM Contributions c WHERE c.wish_id = w.wish_id)";

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, name);
            stmt.setString(2, description);
            stmt.setDouble(3, price);
            stmt.setString(4, imagePath);
            stmt.setString(5, productUrl);
            stmt.setInt(6, wishId);
            stmt.setInt(7, userId);
            stmt.setInt(8, userId);

            if (stmt.executeUpdate() > 0) {
                return true;
            }
        }

        // A valid no-op edit may report zero changed rows on MySQL.
        String stillEditable = "SELECT 1 FROM Wishes w JOIN Items i ON i.item_id = w.item_id "
                + "WHERE w.wish_id = ? AND w.user_id = ? AND i.created_by = ? "
                + "AND NOT EXISTS (SELECT 1 FROM Contributions c WHERE c.wish_id = w.wish_id)";
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(stillEditable)) {
            stmt.setInt(1, wishId);
            stmt.setInt(2, userId);
            stmt.setInt(3, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Delete a wish belonging to a user.
    public boolean deleteWish(int userId, int wishId)
            throws SQLException {

        String sql
                = "DELETE FROM Wishes "
                + "WHERE wish_id = ? AND user_id = ? "
                + "AND NOT EXISTS (SELECT 1 FROM Contributions c WHERE c.wish_id = Wishes.wish_id)";

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, wishId);
            stmt.setInt(2, userId);

            return stmt.executeUpdate() > 0;
        }
    }

    // Search within the current user's wishlist.
    // Contribution totals are omitted here; record existence is returned separately.
    public List<WishlistItem> searchMyWishlist(
            int userId, String keyword) throws SQLException {

        String sql
                = "SELECT w.wish_id, w.status, "
                + "i.item_id, i.name, i.description, i.price, "
                + "i.image_path, i.product_url, (i.created_by IS NULL) AS catalog_item, "
                + "EXISTS (SELECT 1 FROM Contributions cx WHERE cx.wish_id = w.wish_id) AS has_contributions, "
                + "(g.delivery_id IS NOT NULL) AS has_gift_delivery, g.delivery_id, g.video_path "
                + "FROM Wishes w "
                + "JOIN Items i ON w.item_id = i.item_id "
                + "LEFT JOIN Gift_Deliveries g ON g.wish_id = w.wish_id "
                + "WHERE w.user_id = ? "
                + "AND (i.name LIKE ? OR i.description LIKE ?) "
                + "ORDER BY w.wish_id DESC";

        List<WishlistItem> items = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement stmt = con.prepareStatement(sql)) {

            String search = "%" + keyword + "%";

            stmt.setInt(1, userId);
            stmt.setString(2, search);
            stmt.setString(3, search);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapWishlistItem(rs, false, true));
                }
            }
        }

        return items;
    }

    // Map a ResultSet row to a WishlistItem object.
    private WishlistItem mapWishlistItem(
            ResultSet rs, boolean includeContributions, boolean includeVideoPath)
            throws SQLException {

        WishlistItem item = new WishlistItem();

        item.setWishId(rs.getInt("wish_id"));
        item.setItemId(rs.getInt("item_id"));
        item.setName(rs.getString("name"));
        item.setDescription(rs.getString("description"));
        item.setPrice(rs.getDouble("price"));
        item.setImagePath(rs.getString("image_path"));
        item.setProductUrl(rs.getString("product_url"));
        item.setStatus(rs.getString("status"));
        item.setCatalogItem(rs.getBoolean("catalog_item"));
        item.setHasContributions(rs.getBoolean("has_contributions"));
        item.setHasGiftDelivery(rs.getBoolean("has_gift_delivery"));
        if (includeVideoPath) {
            int deliveryId = rs.getInt("delivery_id");
            if (!rs.wasNull()) {
                item.setDeliveryId(deliveryId);
            }
            item.setVideoPath(rs.getString("video_path"));
        }

        if (includeContributions) {
            item.setTotalContributions(rs.getBigDecimal("total_contributions"));
        }

        return item;
    }
}
