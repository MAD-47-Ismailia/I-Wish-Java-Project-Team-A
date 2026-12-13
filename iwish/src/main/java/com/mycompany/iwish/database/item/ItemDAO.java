/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.item;

import com.mycompany.iwish.database.item.Item;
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
public class ItemDAO {

    // 1. Add New Item
    public int addItem(Item item) throws SQLException {

        String sql =
                "INSERT INTO Items " +
                "(created_by, name, description, price, image_path, product_url) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            if (item.getCreatedBy() == null) {
                stmt.setNull(1, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(1, item.getCreatedBy());
            }

            stmt.setString(2, item.getName());
            stmt.setString(3, item.getDescription());
            stmt.setDouble(4, item.getPrice());
            stmt.setString(5, item.getImagePath());
            stmt.setString(6, item.getProductUrl());

            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("Failed to insert item.");
    }

    // 2. Get Item By ID
    public Item getItemById(int itemId) throws SQLException {

        String sql =
                "SELECT * FROM Items WHERE item_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, itemId);

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {
                    return mapItem(rs);
                }
            }
        }

        return null;
    }

    // 3. Get All Items
    public List<Item> getAllItems() throws SQLException {

        String sql =
                "SELECT * FROM Items ORDER BY item_id DESC";

        List<Item> items = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                items.add(mapItem(rs));
            }
        }

        return items;
    }
    
    // Get Admin-Created Items Only
    public List<Item> getAdminItems() throws SQLException {

        String sql =
                "SELECT * FROM Items " +
                "WHERE created_by IS NULL " +
                "ORDER BY item_id DESC";

        List<Item> items = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                items.add(mapItem(rs));
            }
        }

        return items;
    }
    
    // 4. Get Items Created By A Specific User
    public List<Item> getItemsByUser(int userId) throws SQLException {

        String sql =
                "SELECT * FROM Items " +
                "WHERE created_by = ? " +
                "ORDER BY item_id DESC";

        List<Item> items = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    items.add(mapItem(rs));
                }
            }
        }

        return items;
    }

    // 5. Update Item
    public boolean updateItem(Item item) throws SQLException {

        String sql =
                "UPDATE Items SET " +
                "name = ?, " +
                "description = ?, " +
                "price = ?, " +
                "image_path = ?, " +
                "product_url = ? " +
                "WHERE item_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, item.getName());
            stmt.setString(2, item.getDescription());
            stmt.setDouble(3, item.getPrice());
            stmt.setString(4, item.getImagePath());
            stmt.setString(5, item.getProductUrl());
            stmt.setInt(6, item.getItemId());

            return stmt.executeUpdate() > 0;
        }
    }

    // 6. Delete Item
    public boolean deleteItem(int itemId) throws SQLException {

        // Do not delete an item that is referenced by a Wish
        String sql =
                "DELETE FROM Items " +
                "WHERE item_id = ? " +
                "AND NOT EXISTS (" +
                "    SELECT 1 FROM Wishes WHERE item_id = ?" +
                ")";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, itemId);
            stmt.setInt(2, itemId);

            return stmt.executeUpdate() > 0;
        }
    }

    // Helper Method: Convert ResultSet Row To Item Object
    private Item mapItem(ResultSet rs) throws SQLException {

        int createdByValue = rs.getInt("created_by");

        Integer createdBy = rs.wasNull()
                ? null
                : createdByValue;

        return new Item(
                rs.getInt("item_id"),
                createdBy,
                rs.getString("name"),
                rs.getString("description"),
                rs.getDouble("price"),
                rs.getString("image_path"),
                rs.getString("product_url")
        );
    }
}