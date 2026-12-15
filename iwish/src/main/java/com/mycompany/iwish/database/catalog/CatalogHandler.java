/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.catalog;

/**
 *
 * @author engmg
 */
public interface CatalogHandler {
    // Client operations
    String getAllCatalogItems();

    String getCatalogItemById(int itemId);

    String searchCatalog(String keyword);

    // Admin operations
    String addCatalogItem(
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    );

    String updateCatalogItem(
            int itemId,
            String name,
            String description,
            double price,
            String imagePath,
            String productUrl
    );

    String deleteCatalogItem(int itemId);
}
