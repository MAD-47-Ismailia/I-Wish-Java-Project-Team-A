/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.wishlist.models;

import java.util.ArrayList;
import java.util.List;
import javafx.scene.image.Image;

/**
 *
 * @author engmg
 */
public class FriendModel {
    public String name;
    public int noWishes;
    public final List<WishlistItemModel> wishes = new ArrayList<>();
    private String imgPath;
    
    public FriendModel(String name, int noWishes, String imgPath){
        this.imgPath = imgPath;
        this.name = name;
        this.noWishes = noWishes;
    }
    
    public void setImgPath(String imgPath){
        this.imgPath = imgPath;
    }
    
    public Image getImage(){
         if (imgPath == null || imgPath.isBlank()) {
            return null;
        }
         
        if (imgPath.startsWith("file:") ||
            imgPath.startsWith("http://") ||
            imgPath.startsWith("https://")) {

            return new Image(imgPath);
        }

        
        var imageStream = getClass().getResourceAsStream(imgPath.startsWith("/") ? imgPath : "/" + imgPath);
        return imageStream == null ? null : new Image(imageStream);
    }

    public FriendModel addWish(WishlistItemModel wish) {
        if (wish != null) wishes.add(wish);
        noWishes = wishes.size();
        return this;
    }
}
