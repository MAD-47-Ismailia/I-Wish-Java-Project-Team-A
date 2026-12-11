/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.wishlist.models;

import com.mycompany.iwish.client.utils.MediaLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javafx.scene.image.Image;

/**
 *
 * @author engmg
 */
public class FriendModel {
    private final String id;
    public String name;
    public int noWishes;
    public final List<WishlistItemModel> wishes = new ArrayList<>();
    private String imgPath;
    
    public FriendModel(String name, int noWishes, String imgPath){
        this(UUID.randomUUID().toString(), name, noWishes, imgPath);
    }

    public FriendModel(String id, String name, int noWishes, String imgPath){
        this.id = id == null || id.isBlank() ? UUID.randomUUID().toString() : id;
        this.imgPath = imgPath;
        this.name = name;
        this.noWishes = noWishes;
    }

    public String getId() { return id; }

    public int getUserId() {
        return Integer.parseInt(id);
    }
    
    public String getImgPath() {
        return imgPath;
    }

    public void setImgPath(String imgPath) {
        this.imgPath = imgPath;
    }

    public Image getImage() {
        return MediaLoader.loadImmediateIfAvailable(imgPath);
    }

    public FriendModel addWish(WishlistItemModel wish) {
        if (wish != null) wishes.add(wish);
        noWishes = wishes.size();
        return this;
    }
}
