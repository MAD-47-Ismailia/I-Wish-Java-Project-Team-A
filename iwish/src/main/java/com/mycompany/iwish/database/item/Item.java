/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.item;

/**
 *
 * @author engmg
 */
public class Item {

    private int itemId;
    private Integer createdBy;
    private String name;
    private String description;
    private double price;
    private String imagePath;
    private String productUrl;

    // Empty Constructor
    public Item() {}

    // Constructor without ID (for new items)
    public Item(Integer createdBy, String name,
                String description, double price,
                String imagePath, String productUrl) {

        this.createdBy = createdBy;
        this.name = name;
        this.description = description;
        this.price = price;
        this.imagePath = imagePath;
        this.productUrl = productUrl;
    }

    // Constructor with ID
    public Item(int itemId, Integer createdBy, String name,
                String description, double price,
                String imagePath, String productUrl) {
        this.itemId = itemId;
        this.createdBy = createdBy;
        this.name = name;
        this.description = description;
        this.price = price;
        this.imagePath = imagePath;
        this.productUrl = productUrl;
    }

    // Getters and Setters
    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public Integer getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Integer createdBy) {
        this.createdBy = createdBy;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getProductUrl() {
        return productUrl;
    }

    public void setProductUrl(String productUrl) {
        this.productUrl = productUrl;
    }
}
