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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 *
 * @author engmg
 */
public class WishlistDAO {

    // Get all wishes belonging to a user
    public List<Map<String, Object>> getMyWishlist(int userId)
            throws SQLException {

        String sql =
                "SELECT w.wish_id, w.status, " +
                "i.item_id, i.name, i.description, i.price, " +
                "i.image_path, i.product_url " +
                "FROM Wishes w " +
                "JOIN Items i ON w.item_id = i.item_id " +
                "WHERE w.user_id = ? " +
                "ORDER BY w.wish_id DESC";

        List<Map<String, Object>> items = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    Map<String, Object> item = new LinkedHashMap<>();

                    item.put("wishId", rs.getInt("wish_id"));
                    item.put("itemId", rs.getInt("item_id"));
                    item.put("name", rs.getString("name"));
                    item.put("description", rs.getString("description"));
                    item.put("price", rs.getBigDecimal("price"));
                    item.put("imagePath", rs.getString("image_path"));
                    item.put("productUrl", rs.getString("product_url"));
                    item.put("status", rs.getString("status"));

                    items.add(item);
                }
            }
        }

        return items;
    }

    // Get a friend's wishlist, only if they are accepted friends
    public List<Map<String, Object>> getFriendWishlist(
            int userId, int friendId) throws SQLException {

        String sql =
                "SELECT w.wish_id, w.status, " +
                "i.item_id, i.name, i.description, i.price, " +
                "i.image_path, i.product_url " +
                "FROM Wishes w " +
                "JOIN Items i ON w.item_id = i.item_id " +
                "WHERE w.user_id = ? " +
                "AND EXISTS (" +
                "   SELECT 1 FROM Friendships f " +
                "   WHERE f.status = 'ACCEPTED' " +
                "   AND ((f.requester_id = ? AND f.receiver_id = ?) " +
                "   OR (f.requester_id = ? AND f.receiver_id = ?))" +
                ") " +
                "ORDER BY w.wish_id DESC";

        List<Map<String, Object>> items = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, friendId);
            stmt.setInt(2, userId);
            stmt.setInt(3, friendId);
            stmt.setInt(4, friendId);
            stmt.setInt(5, userId);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    items.add(mapWishlistItem(rs));
                }
            }
        }

        return items;
    }

    // Add a new item and its wish in one transaction
    public int addWish(
            int userId,
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    ) throws SQLException {

        String insertItem =
                "INSERT INTO Items " +
                "(created_by, name, description, price, image_path, product_url) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        String insertWish =
                "INSERT INTO Wishes (user_id, item_id) VALUES (?, ?)";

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

    // Update an existing wish and its item
    public boolean updateWish(
            int userId,
            int wishId,
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    ) throws SQLException {

        String sql =
                "UPDATE Items i " +
                "JOIN Wishes w ON w.item_id = i.item_id " +
                "SET i.name = ?, i.description = ?, i.price = ?, " +
                "i.image_path = ?, i.product_url = ? " +
                "WHERE w.wish_id = ? AND w.user_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, name);
            stmt.setString(2, description);
            stmt.setDouble(3, price);
            stmt.setString(4, imagePath);
            stmt.setString(5, productUrl);
            stmt.setInt(6, wishId);
            stmt.setInt(7, userId);

            return stmt.executeUpdate() > 0;
        }
    }

    // Delete a wish belonging to a user
    public boolean deleteWish(int userId, int wishId)
            throws SQLException {

        String sql =
                "DELETE FROM Wishes " +
                "WHERE wish_id = ? AND user_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, wishId);
            stmt.setInt(2, userId);

            return stmt.executeUpdate() > 0;
        }
    }

    // Search within a user's wishlist
    public List<Map<String, Object>> searchMyWishlist(
            int userId, String keyword) throws SQLException {

        String sql =
                "SELECT w.wish_id, w.status, " +
                "i.item_id, i.name, i.description, i.price, " +
                "i.image_path, i.product_url " +
                "FROM Wishes w " +
                "JOIN Items i ON w.item_id = i.item_id " +
                "WHERE w.user_id = ? " +
                "AND (i.name LIKE ? OR i.description LIKE ?) " +
                "ORDER BY w.wish_id DESC";

        List<Map<String, Object>> items = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            String search = "%" + keyword + "%";

            stmt.setInt(1, userId);
            stmt.setString(2, search);
            stmt.setString(3, search);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    items.add(mapWishlistItem(rs));
                }
            }
        }

        return items;
    }

    // Convert one ResultSet row into a Map
    private Map<String, Object> mapWishlistItem(ResultSet rs)
            throws SQLException {

        Map<String, Object> item = new LinkedHashMap<>();

        item.put("wishId", rs.getInt("wish_id"));
        item.put("itemId", rs.getInt("item_id"));
        item.put("name", rs.getString("name"));
        item.put("description", rs.getString("description"));
        item.put("price", rs.getBigDecimal("price"));
        item.put("imagePath", rs.getString("image_path"));
        item.put("productUrl", rs.getString("product_url"));
        item.put("status", rs.getString("status"));

        return item;
    }
}