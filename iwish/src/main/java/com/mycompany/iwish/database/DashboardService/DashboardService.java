/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.DashboardService;

/**
 *
 * @author COMPUMARTS
 */


import com.mycompany.iwish.database.Friendship.Friendship;
import com.mycompany.iwish.database.Friendship.FriendshipDAO;
import com.mycompany.iwish.database.Notification.NotificationDAO;
import com.mycompany.iwish.database.User.UserDAO;
import com.mycompany.iwish.database.Wish.WishDAO;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DashboardService {

    private final UserDAO users = new UserDAO();
    private final FriendshipDAO friendships = new FriendshipDAO();
    private final WishDAO wishes = new WishDAO();
    private final NotificationDAO notifications = new NotificationDAO();

    
    public static class DashboardData {
        public String userName;
        public int friendsCount;
        public int wishesCount;
        public int totalContributed;
        public int unreadNotifications;
        public List<String> friendNames = new ArrayList<>();
    }

    public DashboardData load(int myId) throws SQLException {
        DashboardData d = new DashboardData();
        d.userName = users.getUserName(myId);
        d.wishesCount = wishes.countByUser(myId);
        d.totalContributed = wishes.totalContributed(myId);
        d.unreadNotifications = notifications.countUnread(myId);

        List<Friendship> friends = friendships.findAcceptedByUser(myId);
        d.friendsCount = friends.size();
        for (Friendship f : friends.subList(0, Math.min(4, friends.size()))) {
            d.friendNames.add(users.getUserName(f.getOtherUserId(myId)));
        }
        return d;
    }
}