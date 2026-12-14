package com.mycompany.iwish.client.wishlist.models;

import com.mycompany.iwish.client.utils.MediaLoader;
import javafx.scene.image.Image;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.UUID;

public class WishlistItemModel {

    private final String id = UUID.randomUUID().toString();
    private boolean archived;
    private boolean delivered;
    private boolean hasContributions;
    private boolean catalogItem;
    private Integer deliveryId;
    private String giftVideoPath;
    public String title;
    public String description;
    public String link = "";
    private double price;
    private String imgPath;
    private double contributedAmount;
    private int contributorCount;
    private int backendWishId;
    private int catalogItemId;

    public WishlistItemModel(String imgPath, String title, String description, double price) {
        this.imgPath = imgPath;
        this.description = description;
        this.price = price;
        this.title = title;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public int getBackendWishId() {
        return backendWishId;
    }

    public WishlistItemModel setBackendWishId(int backendWishId) {
        this.backendWishId = backendWishId;
        return this;
    }

    public int getCatalogItemId() {
        return catalogItemId;
    }

    public WishlistItemModel setCatalogItemId(int catalogItemId) {
        this.catalogItemId = catalogItemId;
        this.catalogItem = catalogItemId > 0;
        return this;
    }

    /**
     * Stores the backend total without capping it to the wish price.
     */
    public WishlistItemModel setTotalContributions(double amount) {
        contributedAmount = Math.max(0, amount);
        return this;
    }

    public boolean isCatalogItem() {
        return catalogItem;
    }

    public WishlistItemModel setCatalogItem(boolean catalogItem) {
        this.catalogItem = catalogItem;
        return this;
    }

    public Integer getDeliveryId() {
        return deliveryId;
    }

    public WishlistItemModel setDeliveryId(Integer deliveryId) {
        this.deliveryId = deliveryId;
        return this;
    }

    public String getGiftVideoPath() {
        return giftVideoPath;
    }

    public WishlistItemModel setGiftVideoPath(String path) {
        this.giftVideoPath = path;
        return this;
    }

    public boolean hasGiftVideo() {
        return giftVideoPath != null && !giftVideoPath.trim().isEmpty();
    }

    public boolean isArchived() {
        return archived;
    }

    public void archive() {
        archived = true;
    }

    public boolean isDelivered() {
        return delivered;
    }

    public WishlistItemModel setDelivered(boolean delivered) {
        this.delivered = delivered;
        return this;
    }

    public boolean hasContributions() {
        return hasContributions;
    }

    public WishlistItemModel setHasContributions(boolean hasContributions) {
        this.hasContributions = hasContributions;
        return this;
    }

    public String getImagePath() {
        return imgPath;
    }

    public String getPrice() {
        if (price > 1_000_000d) {
            double value;
            String suffix;

            if (price >= 1_000_000_000d) {
                value = price / 1_000_000_000d;
                suffix = "B";
            } else {
                value = price / 1_000_000d;
                suffix = "M";
            }

            DecimalFormat compactFormat = new DecimalFormat(
                    "0.#",
                    DecimalFormatSymbols.getInstance(Locale.US)
            );
            return "EGP " + compactFormat.format(value) + suffix;
        }

        return "EGP " + NumberFormat.getNumberInstance(Locale.US).format(price);
    }

    public double getNumericPrice() {
        return price;
    }

    public double getContributedAmount() {
        return contributedAmount;
    }

    public double getRemainingAmount() {
        return Math.max(0, price - contributedAmount);
    }

    public int getContributorCount() {
        return contributorCount;
    }

    public double getFundingProgress() {
        return price <= 0 ? 1 : Math.min(1, contributedAmount / price);
    }

    public boolean isFullyFunded() {
        return getRemainingAmount() <= 0.005;
    }

    public boolean addContribution(double amount) {
        if (!Double.isFinite(amount) || amount <= 0 || amount > getRemainingAmount()) {
            return false;
        }

        contributedAmount += amount;
        contributorCount++;
        hasContributions = true;
        return true;
    }

    public WishlistItemModel setContributionState(double amount, int contributors) {
        contributedAmount = Math.max(0, Math.min(price, amount));
        contributorCount = Math.max(0, contributors);
        hasContributions = contributedAmount > 0 || contributorCount > 0;
        return this;
    }

    public void setImgPath(String imgPath) {
        this.imgPath = imgPath;
    }

    public Image getImage() {
        return MediaLoader.loadImmediateIfAvailable(imgPath);
    }

}
