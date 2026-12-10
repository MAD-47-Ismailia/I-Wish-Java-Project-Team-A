/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.catalog;

import com.mycompany.iwish.database.DatabaseConnection;
import com.mycompany.iwish.database.item.Item;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author engmg
 */
public class CatalogDAO  {

    // 1. Get All Catalog Items
    public List<Item> getAllCatalogItems() throws SQLException {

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

    // 2. Get Catalog Item By ID
    public Item getCatalogItemById(int itemId)
            throws SQLException {

        String sql =
                "SELECT * FROM Items " +
                "WHERE item_id = ? AND created_by IS NULL";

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

    // 3. Search Catalog
    public List<Item> searchCatalog(String keyword)
            throws SQLException {

        String sql =
                "SELECT * FROM Items " +
                "WHERE created_by IS NULL " +
                "AND (name LIKE ? OR description LIKE ?) " +
                "ORDER BY item_id DESC";

        List<Item> items = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            String search = "%" + keyword + "%";

            stmt.setString(1, search);
            stmt.setString(2, search);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    items.add(mapItem(rs));
                }
            }
        }

        return items;
    }

    // 4. Add Catalog Item
    public int addCatalogItem(Item item) throws SQLException {

        String sql =
                "INSERT INTO Items " +
                "(created_by, name, description, price, image_path, product_url) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            // NULL means this is an Admin Catalog Item
            stmt.setNull(1, Types.INTEGER);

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

        throw new SQLException("Failed to add catalog item.");
    }

    // 5. Update Catalog Item
    public boolean updateCatalogItem(Item item)
            throws SQLException {

        String sql =
                "UPDATE Items SET " +
                "name = ?, " +
                "description = ?, " +
                "price = ?, " +
                "image_path = ?, " +
                "product_url = ? " +
                "WHERE item_id = ? AND created_by IS NULL";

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

    // 6. Delete Catalog Item
    public boolean deleteCatalogItem(int itemId)
            throws SQLException {

        String sql =
                "DELETE FROM Items " +
                "WHERE item_id = ? " +
                "AND created_by IS NULL " +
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

    // Helper: Convert ResultSet to Item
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