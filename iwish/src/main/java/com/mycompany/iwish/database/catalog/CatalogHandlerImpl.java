/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.catalog;

import com.mycompany.iwish.database.item.Item;
import com.mycompany.iwish.utils.JsonResponseHandler;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

/**
 *
 * @author engmg
 */
public class CatalogHandlerImpl implements CatalogHandler{
    

    private final CatalogDAO catalogDAO;

    public CatalogHandlerImpl() {
        this.catalogDAO = new CatalogDAO();
    }

    // 1. Get All Catalog Items
    @Override
    public String getAllCatalogItems() {

        try {
            List<Item> items = catalogDAO.getAllCatalogItems();

            return JsonResponseHandler.success(
                    "Catalog items retrieved successfully",
                    items
            );

        } catch (SQLException e) {
            e.printStackTrace();

            return JsonResponseHandler.error(
                    "Failed to retrieve catalog items"
            );
        }
    }

    // 2. Get Catalog Item By ID
    @Override
    public String getCatalogItemById(int itemId) {

        try {
            Item item = catalogDAO.getCatalogItemById(itemId);

            if (item == null) {
                return JsonResponseHandler.error(
                        "Catalog item not found"
                );
            }

            return JsonResponseHandler.success(
                    "Catalog item retrieved successfully",
                    item
            );

        } catch (SQLException e) {
            e.printStackTrace();

            return JsonResponseHandler.error(
                    "Failed to retrieve catalog item"
            );
        }
    }

    // 3. Search Catalog
    @Override
    public String searchCatalog(String keyword) {

        try {
            if (keyword == null) {
                keyword = "";
            }

            List<Item> items =
                    catalogDAO.searchCatalog(keyword.trim());

            return JsonResponseHandler.success(
                    "Catalog search completed successfully",
                    items
            );

        } catch (SQLException e) {
            e.printStackTrace();

            return JsonResponseHandler.error(
                    "Failed to search catalog"
            );
        }
    }

    // 4. Add Catalog Item
    @Override
    public String addCatalogItem(
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    ) {

        try {
            if (name == null || name.trim().isEmpty()) {
                return JsonResponseHandler.error(
                        "Product name is required"
                );
            }

            if (price < 0) {

                return JsonResponseHandler.error(
                        "Invalid product price"
                );
            }

            Item item = new Item(
                    null,
                    name.trim(),
                    description,
                    price,
                    imagePath,
                    productUrl
            );

            int itemId = catalogDAO.addCatalogItem(item);

            return JsonResponseHandler.success(
                    "Catalog item added successfully",
                    Collections.singletonMap("itemId", itemId)
            );

        } catch (SQLException e) {
            e.printStackTrace();

            return JsonResponseHandler.error(
                    "Failed to add catalog item"
            );
        }
    }

    // 5. Update Catalog Item
    @Override
    public String updateCatalogItem(
            int itemId,
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    ) {

        try {
            if (name == null || name.trim().isEmpty()) {
                return JsonResponseHandler.error(
                        "Product name is required"
                );
            }

            if (price < 0) {

                return JsonResponseHandler.error(
                        "Invalid product price"
                );
            }

            Item item = new Item(
                    itemId,
                    null,
                    name.trim(),
                    description,
                    price,
                    imagePath,
                    productUrl
            );

            boolean updated = catalogDAO.updateCatalogItem(item);

            if (!updated) {
                return JsonResponseHandler.error(
                        "Catalog item not found"
                );
            }

            return JsonResponseHandler.success(
                    "Catalog item updated successfully",
                    Collections.singletonMap("itemId", itemId)
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error(
                    "Failed to update catalog item"
            );
        }
    }

    // 6. Delete Catalog Item
    @Override
    public String deleteCatalogItem(int itemId) {

        try {
            boolean deleted =
                    catalogDAO.deleteCatalogItem(itemId);

            if (!deleted) {
                return JsonResponseHandler.error(
                        "Item not found or already used in a wishlist"
                );
            }

            return JsonResponseHandler.success(
                    "Catalog item deleted successfully",
                    Collections.singletonMap("itemId", itemId)
            );

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error(
                    "Failed to delete catalog item"
            );
        }
    }
}