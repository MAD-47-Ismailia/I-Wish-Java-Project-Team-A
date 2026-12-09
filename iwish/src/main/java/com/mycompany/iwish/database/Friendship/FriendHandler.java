/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.Friendship;

/**
 *
 * @author COMPUMARTS
 */

import com.mycompany.iwish.database.Friendship.Friendship;
import com.mycompany.iwish.database.Friendship.FriendshipDAO;
import com.mycompany.iwish.database.User.UserDAO;
import com.mycompany.iwish.database.Wish.WishDAO;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class FriendHandler {

    private final FriendshipDAO friendships = new FriendshipDAO();
    private final UserDAO users = new UserDAO();
    private final WishDAO wishes = new WishDAO();

 
    public static class FriendCard {
        public int userId;
        public String name;
        public int wishesCount;
    }

    public List<FriendCard> getFriends(int myId) throws SQLException {
        List<FriendCard> cards = new ArrayList<>();
        for (Friendship f : friendships.findAcceptedByUser(myId)) {
            cards.add(card(f.getOtherUserId(myId)));
        }
        return cards;
    }

    public List<FriendCard> getRequests(int myId) throws SQLException {
        List<FriendCard> cards = new ArrayList<>();
        for (Friendship f : friendships.findPendingForReceiver(myId)) {
            cards.add(card(f.getRequesterId()));
        }
        return cards;
    }

    public String sendRequest(int myId, String email) throws SQLException {
        if (email == null || email.trim().isEmpty()) return "Enter an email";
        int friendId = friendships.findUserIdByEmail(email);
        if (friendId == -1) return "No user with this email";
        if (friendId == myId) return "You can't add yourself";
        if (friendships.existsBetween(myId, friendId)) return "Already friends or request pending";
        boolean sent = friendships.insert(new Friendship(myId, friendId, "PENDING", null));
        return sent ? "Request sent" : "Something went wrong";
    }

    public boolean accept(int myId, int requesterId) throws SQLException {
        return friendships.updateStatus(requesterId, myId, "ACCEPTED");
    }

    public boolean decline(int myId, int requesterId) throws SQLException {
        return friendships.delete(requesterId, myId);
    }

    public boolean removeFriend(int myId, int friendId) throws SQLException {
       
        return friendships.delete(myId, friendId) || friendships.delete(friendId, myId);
    }

    private FriendCard card(int userId) throws SQLException {
        FriendCard c = new FriendCard();
        c.userId = userId;
        c.name = users.getUserName(userId);
        c.wishesCount = wishes.countByUser(userId);
        return c;
    }
}