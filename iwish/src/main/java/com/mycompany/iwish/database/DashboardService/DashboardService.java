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
import com.mycompany.iwish.database.auth.User;
import com.mycompany.iwish.database.auth.UserDAO;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DashboardService {

    private final UserDAO users = new UserDAO();
    private final FriendshipDAO friendships = new FriendshipDAO();

    public static class UpcomingBirthday {
        public int userId;
        public String fullName;
        public String month;
        public int day;
        public long daysUntil;
        public int wishesCount;
    }

    public static class FriendPreview {
        public int userId;
        public String fullName;
        public String profilePicture;
    }

    public static class DashboardData {
        public String userName;
        public String profilePicture;
        public int friendsCount;
        public int wishesCount;
        public int totalContributed;
        public int unreadNotifications;
        public List<String> friendNames = new ArrayList<>();
        public List<FriendPreview> friends = new ArrayList<>();
        public UpcomingBirthday upcomingBirthday;
    }

    public DashboardData load(int myId) throws SQLException {
        DashboardData d = new DashboardData();
        User me = users.findById(myId);
        d.userName = me == null ? "Unknown" : me.getFullName();
        d.profilePicture = me == null ? null : me.getProfilePicture();
        d.wishesCount = friendships.countWishes(myId);


        d.totalContributed = 0;
        d.unreadNotifications = 0;

        List<Friendship> friends = friendships.findAcceptedByUser(myId);
        d.friendsCount = friends.size();
        List<User> friendUsers = new ArrayList<>(friends.size());
        for (Friendship f : friends) {
            User friendUser = users.findById(f.getOtherUserId(myId));
            if (friendUser != null) {
                friendUsers.add(friendUser);
                if (d.friendNames.size() < 4) {
                    d.friendNames.add(friendUser.getFullName());
                }
                if (d.friends.size() < 4) {
                    FriendPreview fp = new FriendPreview();
                    fp.userId = friendUser.getUserId();
                    fp.fullName = friendUser.getFullName();
                    fp.profilePicture = friendUser.getProfilePicture();
                    d.friends.add(fp);
                }
            } else if (d.friendNames.size() < 4) {
                d.friendNames.add("Unknown");
            }
        }
        d.upcomingBirthday = findNearestBirthday(friendUsers, LocalDate.now());
        return d;
    }

    UpcomingBirthday findNearestBirthday(List<User> friendUsers, LocalDate today) throws SQLException {
        UpcomingBirthday nearest = null;
        for (User friend : friendUsers) {
            if (friend == null || friend.getBirthdate() == null) {
                continue;
            }
            LocalDate nextBirthday = nextBirthdayOnOrAfter(friend.getBirthdate(), today);
            long daysUntil = ChronoUnit.DAYS.between(today, nextBirthday);
            if (nearest == null || daysUntil < nearest.daysUntil) {
                nearest = new UpcomingBirthday();
                nearest.userId = friend.getUserId();
                nearest.fullName = friend.getFullName();
                nearest.month = nextBirthday.getMonth()
                        .getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                        .toUpperCase(Locale.ENGLISH);
                nearest.day = nextBirthday.getDayOfMonth();
                nearest.daysUntil = daysUntil;
                nearest.wishesCount = friendships.countWishes(friend.getUserId());
            }
        }
        return nearest;
    }

    static LocalDate nextBirthdayOnOrAfter(LocalDate birthdate, LocalDate today) {
        LocalDate candidate = birthdate.withYear(today.getYear());
        if (candidate.isBefore(today)) {
            candidate = birthdate.withYear(today.getYear() + 1);
        }
        return candidate;
    }
}