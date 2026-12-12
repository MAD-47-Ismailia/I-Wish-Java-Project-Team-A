/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dashboard;


import com.mycompany.iwish.client.App;
import java.util.Map;
import com.mycompany.iwish.client.wishlist.WishlistController;

public final class Navigator {

   
    private static final Map<String, String> ROUTES = Map.ofEntries(
            
            Map.entry("signin",             "signin"),
            Map.entry("signup",             "signup"),

           
            Map.entry("dashboard",          "home"),
            Map.entry("wishlist",           "wishlist"),
            Map.entry("friends",            "Friends"),
            Map.entry("messages",           "messages"),
            Map.entry("notifications",      "notifications"),
            Map.entry("settings",           "settings_profile"),

            
            Map.entry("add-wish",           "add_wish"),
            Map.entry("friends-wishlists",  "friends_wishlists"),
            Map.entry("friend-wishes",      "friend_wishes"),
            Map.entry("gift-video",         "gift_video"),
            Map.entry("fully-funded",       "fully_funded"),
            Map.entry("gift",               "gift"),

            
            Map.entry("secret-chats",       "secret_chats"),

            
            Map.entry("settings-security",  "settings_security"),
            Map.entry("settings-about",     "settings_about")
    );

    private Navigator() {}

    public static void go(String key) {
        if ("wishlist".equals(key)) {
            try {
                App.setRootResource("/com/mycompany/iwish/client/wishlist/wishlist.fxml");
            } catch (Exception e) {
                System.err.println("Navigator: failed to open the wishlist screen");
                e.printStackTrace();
            }
            return;
        }
        if ("settings".equals(key)) {
            try {
                App.setRootResource("/com/mycompany/iwish/client/settings/Settings.fxml");
            } catch (Exception e) {
                System.err.println("Navigator: failed to open the settings screen");
                e.printStackTrace();
            }
            return;
        }
        if ("notifications".equals(key)) {
            try {
                App.setRootResource("/com/mycompany/iwish/client/notifications/Notifications.fxml");
            } catch (Exception e) {
                System.err.println("Navigator: failed to open the notifications screen");
                e.printStackTrace();
            }
            return;
        }
//        if ("friend_wishlists".equals(key)) {
//            try {
//                App.setRootResource("/com/mycompany/iwish/client/wishlist/wishlist.fxml");
//            } catch (Exception e) {
//                System.err.println("Navigator: failed to open friend wishlists");
//                e.printStackTrace();
//            }
//            return;
//        }
            if ("friend_wishlists".equals(key) || "friend-wishes".equals(key) || "friends-wishlists".equals(key)) {
            WishlistController.openFriendsTab();
            return;
        }

        if ("messages".equals(key)) {
            try {
                App.setRootResource("/com/mycompany/iwish/client/chat/chat.fxml");
            } catch (Exception e) {
                System.err.println("Navigator: failed to open the messages screen");
                e.printStackTrace();
            }
            return;
        }

        String target = ROUTES.get(key);
        if (target == null) {
            System.err.println("Navigator: no route for key '" + key + "'");
            return;
        }
       
        if (Navigator.class.getResource("/dashboard/" + target + ".fxml") == null) {
            System.err.println("Navigator: screen not built yet -> /dashboard/" + target + ".fxml");
            return;
        }
        try {
            App.setRoot(target);
        } catch (Exception e) {
            System.err.println("Navigator: failed to open '" + target + "'");
            e.printStackTrace();
        }

    
        
    }
}
