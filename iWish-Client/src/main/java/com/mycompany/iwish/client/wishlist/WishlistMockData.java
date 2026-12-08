package com.mycompany.iwish.client.wishlist;

import com.mycompany.iwish.client.wishlist.models.FriendModel;
import com.mycompany.iwish.client.wishlist.models.WishlistItemModel;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

public final class WishlistMockData {
    private static final String CAMERA = "/imgs/Instax Mini 12 Camera.png";

    public static final List<WishlistItemModel> MY_WISHES = new ArrayList<>(List.of(
        wish("Instax Mini 12 Camera", "For capturing all the little moments.", 89.95, CAMERA),
        wish("Sony WH-1000XM5", "A little quiet for my daily commute.", 348.00, CAMERA).setContributionState(120.00, 2),
        wish("The Everyday Tote", "A beautiful bag for my next chapter.", 128.00, CAMERA),
        wish("My morning mug", "For slow mornings, warm tea and a little everyday joy.", 24.00, CAMERA),
        wish("A weekend in Alexandria", "A sunny weekend by the sea with my favorite people.", 220.00, CAMERA),
        wish("The Little Book of Calm", "A thoughtful read for quieter evenings.", 18.50, CAMERA).setDelivered(true),
        wish("Wireless Desk Lamp", "Soft warm light for my reading corner.", 56.00, CAMERA),
        wish("Ceramic Plant Pot", "A new home for the little olive tree.", 32.00, CAMERA),
        wish("Travel Journal", "Somewhere lovely to keep the next collection of memories.", 15.00, CAMERA)
    ));

    public static final List<WishlistItemModel> CATALOG = List.of(
        wish("Instax Mini 12 Camera", "For capturing all the little moments.", 89.95, CAMERA),
        wish("Sony WH-1000XM5", "A little quiet for my daily commute.", 348.00, CAMERA),
        wish("The Everyday Tote", "A beautiful bag for my next chapter.", 128.00, CAMERA),
        wish("My morning mug", "For slow mornings, warm tea and a little everyday joy.", 24.00, CAMERA),
        wish("Wireless Desk Lamp", "Soft warm light for a favorite reading corner.", 56.00, CAMERA),
        wish("Travel Journal", "Somewhere lovely to keep the next collection of memories.", 15.00, CAMERA)
    );

    public static final List<FriendModel> FRIENDS = new ArrayList<>(List.of(
        friend("Sarah Adel", wish("Instax Mini 12 Camera", "For capturing all our little adventures.", 100.00, CAMERA).setContributionState(52.00, 3)),
        friend("Sophie Chen", wish("Fujifilm Instax Mini 12", "For capturing all our little adventures.", 89.95, CAMERA).setContributionState(47.00, 2), wish("Fujifilm Instax Mini 12", "For capturing all our little adventures.", 89.95, CAMERA).setContributionState(47.00, 2), wish("Fujifilm Instax Mini 12", "For capturing all our little adventures.", 89.95, CAMERA).setContributionState(47.00, 2), wish("Fujifilm Instax Mini 12", "For capturing all our little adventures.", 89.95, CAMERA).setContributionState(47.00, 2), wish("Fujifilm Instax Mini 12", "For capturing all our little adventures.", 89.95, CAMERA).setContributionState(47.00, 2), wish("Fujifilm Instax Mini 12", "For capturing all our little adventures.", 89.95, CAMERA).setContributionState(47.00, 2), wish("Sunday brunch set", "A cheerful set for hosting friends.", 42.00, CAMERA), wish("Wildflower bouquet", "A bright bunch for the kitchen table.", 26.00, CAMERA)),
        friend("Amira Hassan", wish("Gold initial necklace", "A simple everyday piece with a personal touch.", 76.00, CAMERA), wish("Leather notebook", "For plans, lists and little ideas.", 21.00, CAMERA)),
        friend("Luca Moretti", wish("Pour-over coffee set", "Slow coffee mornings at home.", 58.00, CAMERA), wish("Canvas weekender", "Ready for a spontaneous two-day trip.", 112.00, CAMERA), wish("Vinyl record player", "For listening to the old favorites.", 185.00, CAMERA)),
        friend("Maya Patel", wish("Botanical art print", "A little color for the living room.", 39.00, CAMERA), wish("Scented candle set", "Warm cedar and citrus for cozy evenings.", 34.00, CAMERA)),
        friend("Omar Nabil", wish("Everyday headphones", "Good sound for the ride across town.", 129.00, CAMERA), wish("City cycling kit", "A few thoughtful upgrades for the bike.", 67.00, CAMERA), wish("Cookbook: Gather", "Recipes for long dinners with friends.", 31.00, CAMERA), wish("Compact tool set", "For the next small home project.", 49.00, CAMERA))
    ));
    public static final Set<String> GIFT_INTENTS = new HashSet<>();

    private WishlistMockData() { }

    private static WishlistItemModel wish(String title, String description, double price, String image) {
        return new WishlistItemModel(image, title, description, price);
    }

    private static FriendModel friend(String name, WishlistItemModel... wishes) {
        FriendModel friend = new FriendModel(name, wishes.length, "/imgs/images.jpg");
        for (WishlistItemModel wish : wishes) friend.addWish(wish);
        return friend;
    }
}
