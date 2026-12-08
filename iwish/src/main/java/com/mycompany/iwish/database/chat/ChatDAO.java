/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.chat;



import com.mycompany.iwish.database.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author ok
 */
public class ChatDAO {
    
    
    public static final String DIRECT = "DIRECT";
    public static final String GROUP = "GROUP";

    private static final String MESSAGE_SELECT =
            "SELECT m.message_id, m.conversation_id, m.sender_id, u.full_name, m.content, m.sent_at "
            + "FROM Messages m JOIN Users u ON u.user_id = m.sender_id ";

    // ------------------------------------------------------------ sidebar

    /* Friends tab: the user's direct chats, newest activity first. */
    public List<ConversationSummary> getDirectConversations(int userId) throws SQLException {
        String sql =
            "SELECT c.conversation_id, u.user_id AS other_id, u.full_name, "
            + "  (SELECT m.content FROM Messages m WHERE m.conversation_id = c.conversation_id "
            + "   ORDER BY m.sent_at DESC, m.message_id DESC LIMIT 1) AS last_content, "
            + "  (SELECT m.sent_at FROM Messages m WHERE m.conversation_id = c.conversation_id "
            + "   ORDER BY m.sent_at DESC, m.message_id DESC LIMIT 1) AS last_sent_at "
            + "FROM Conversations c "
            + "JOIN Conversation_Participants me ON me.conversation_id = c.conversation_id AND me.user_id = ? "
            + "JOIN Conversation_Participants other ON other.conversation_id = c.conversation_id AND other.user_id <> ? "
            + "JOIN Users u ON u.user_id = other.user_id "
            + "WHERE c.type = 'DIRECT' "
            + "ORDER BY last_sent_at DESC";

        List<ConversationSummary> list = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ConversationSummary s = new ConversationSummary();
                    s.setConversationId(rs.getInt("conversation_id"));
                    s.setType(DIRECT);
                    s.setOtherUserId(rs.getInt("other_id"));
                    s.setOtherFullName(rs.getString("full_name"));
                    s.setDisplayName(rs.getString("full_name"));
                    s.setLastMessage(rs.getString("last_content"));
                    Timestamp t = rs.getTimestamp("last_sent_at");
                    s.setLastSentAt(t == null ? null : t.toLocalDateTime());
                    list.add(s);
                }
            }
        }
        return list;
    }

    /* Secret gifts tab: gift groups the user is in. The gift owner is excluded. */
    public List<ConversationSummary> getGiftGroups(int userId) throws SQLException {
        String sql =
            "SELECT c.conversation_id, c.title, w.wish_id, ow.full_name AS owner_name, "
            + "  i.name AS item_name, i.price, "
            + "  COALESCE((SELECT SUM(amount) FROM Contributions WHERE wish_id = w.wish_id), 0) AS total, "
            + "  (SELECT COUNT(DISTINCT contributor_id) FROM Contributions WHERE wish_id = w.wish_id) AS friends "
            + "FROM Conversations c "
            + "JOIN Conversation_Participants me ON me.conversation_id = c.conversation_id AND me.user_id = ? "
            + "JOIN Wishes w ON w.wish_id = c.wish_id "
            + "JOIN Users ow ON ow.user_id = w.user_id "
            + "JOIN Items i ON i.item_id = w.item_id "
            + "WHERE c.type = 'GROUP' AND w.user_id <> ? "
            + "ORDER BY c.conversation_id";

        List<ConversationSummary> list = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ConversationSummary s = new ConversationSummary();
                    s.setConversationId(rs.getInt("conversation_id"));
                    s.setType(GROUP);
                    s.setTitle(rs.getString("title"));
                    s.setWishId(rs.getInt("wish_id"));
                    s.setItemName(rs.getString("item_name"));
                    s.setFriendsIn(rs.getInt("friends"));
                    s.setFundedPercent(percent(rs.getDouble("total"), rs.getDouble("price")));
                    s.setDisplayName(firstName(rs.getString("owner_name")) + "'s birthday gift");
                    list.add(s);
                }
            }
        }
        return list;
    }

    // ------------------------------------------------------------ open a chat

    /* All messages of a conversation, oldest first. */
    public List<ChatMessage> getMessages(int conversationId) throws SQLException {
        String sql = MESSAGE_SELECT + "WHERE m.conversation_id = ? ORDER BY m.sent_at, m.message_id";
        List<ChatMessage> list = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapMessage(rs));
                }
            }
        }
        return list;
    }

    /* Gift card data for a gift group, or null if the conversation is not a gift group. */
    public GiftInfo getGiftInfo(int conversationId) throws SQLException {
        String sql =
            "SELECT w.wish_id, w.user_id AS owner_id, ow.full_name AS owner_name, "
            + "  i.name AS item_name, i.price, "
            + "  COALESCE((SELECT SUM(amount) FROM Contributions WHERE wish_id = w.wish_id), 0) AS total, "
            + "  (SELECT COUNT(DISTINCT contributor_id) FROM Contributions WHERE wish_id = w.wish_id) AS friends "
            + "FROM Conversations c "
            + "JOIN Wishes w ON w.wish_id = c.wish_id "
            + "JOIN Users ow ON ow.user_id = w.user_id "
            + "JOIN Items i ON i.item_id = w.item_id "
            + "WHERE c.conversation_id = ? AND c.type = 'GROUP'";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                GiftInfo g = new GiftInfo();
                g.setWishId(rs.getInt("wish_id"));
                g.setOwnerId(rs.getInt("owner_id"));
                g.setOwnerName(rs.getString("owner_name"));
                g.setItemName(rs.getString("item_name"));
                g.setFriendsIn(rs.getInt("friends"));
                g.setFundedPercent(percent(rs.getDouble("total"), rs.getDouble("price")));
                return g;
            }
        }
    }

    // ------------------------------------------------------------ send

    /* Inserts the message and returns it with its id and the database time. */
    public ChatMessage sendMessage(int conversationId, int senderId, String content) throws SQLException {
        String insert = "INSERT INTO Messages (conversation_id, sender_id, content) VALUES (?, ?, ?)";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, conversationId);
            ps.setInt(2, senderId);
            ps.setString(3, content);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findMessage(con, keys.getInt(1));
                }
            }
            throw new SQLException("Message was inserted but no message_id was returned.");
        }
    }

    // ------------------------------------------------------------ checks (used by ChatActions)

    public boolean isParticipant(int conversationId, int userId) throws SQLException {
        return exists("SELECT 1 FROM Conversation_Participants WHERE conversation_id = ? AND user_id = ?",
                conversationId, userId);
    }

    /* True if this user is the owner of the wish behind the gift group. */
    public boolean isGiftOwner(int conversationId, int userId) throws SQLException {
        return exists("SELECT 1 FROM Conversations c JOIN Wishes w ON w.wish_id = c.wish_id "
                + "WHERE c.conversation_id = ? AND w.user_id = ?", conversationId, userId);
    }

    /* Accepted friendship in either direction. */
    public boolean areFriends(int userA, int userB) throws SQLException {
        String sql = "SELECT 1 FROM Friendships WHERE status = 'ACCEPTED' AND "
                + "((requester_id = ? AND receiver_id = ?) OR (requester_id = ? AND receiver_id = ?))";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userA);
            ps.setInt(2, userB);
            ps.setInt(3, userB);
            ps.setInt(4, userA);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /* User ids of everyone in the conversation (to push a new message to them). */
    public List<Integer> getParticipantIds(int conversationId) throws SQLException {
        String sql = "SELECT user_id FROM Conversation_Participants WHERE conversation_id = ?";
        List<Integer> ids = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    // ------------------------------------------------------------ create conversations

    /* The direct conversation between two users, or null if there is none. */
    public Integer findDirectConversation(int userA, int userB) throws SQLException {
        String sql = "SELECT c.conversation_id FROM Conversations c "
                + "JOIN Conversation_Participants p1 ON p1.conversation_id = c.conversation_id AND p1.user_id = ? "
                + "JOIN Conversation_Participants p2 ON p2.conversation_id = c.conversation_id AND p2.user_id = ? "
                + "WHERE c.type = 'DIRECT' LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userA);
            ps.setInt(2, userB);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    /* Creates a direct conversation with both users (one transaction). Returns its id. */
    public int createDirectConversation(int userA, int userB) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int convId = insertConversation(con, null, DIRECT, null);
                addParticipant(con, convId, userA);
                addParticipant(con, convId, userB);
                con.commit();
                return convId;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /* The gift group of a wish, or null if nobody has contributed yet. */
    public Integer findGiftGroup(int wishId) throws SQLException {
        String sql = "SELECT conversation_id FROM Conversations WHERE wish_id = ? AND type = 'GROUP'";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, wishId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    /* Owner of a wish, or null if the wish doesn't exist. */
    public Integer findWishOwner(int wishId) throws SQLException {
        String sql = "SELECT user_id FROM Wishes WHERE wish_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, wishId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    /* Creates the gift group with its first participant (one transaction). Returns its id. */
    public int createGiftGroup(int wishId, String title, int firstParticipantId) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int convId = insertConversation(con, wishId, GROUP, title);
                addParticipant(con, convId, firstParticipantId);
                con.commit();
                return convId;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /* Adds a user to a conversation. Does nothing if he is already in. */
    public void addParticipant(int conversationId, int userId) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            addParticipant(con, conversationId, userId);
        }
    }

    // ------------------------------------------------------------ helpers

    private int insertConversation(Connection con, Integer wishId, String type, String title)
            throws SQLException {
        String sql = "INSERT INTO Conversations (wish_id, type, title) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (wishId == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, wishId);
            }
            ps.setString(2, type);
            ps.setString(3, title);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("Conversation was inserted but no conversation_id was returned.");
        }
    }

    private void addParticipant(Connection con, int conversationId, int userId) throws SQLException {
        String sql = "INSERT IGNORE INTO Conversation_Participants (conversation_id, user_id) VALUES (?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    private boolean exists(String sql, int a, int b) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, a);
            ps.setInt(2, b);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private ChatMessage findMessage(Connection con, int messageId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MESSAGE_SELECT + "WHERE m.message_id = ?")) {
            ps.setInt(1, messageId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return mapMessage(rs);
            }
        }
    }

    // turns a query row into a ChatMessage
    private ChatMessage mapMessage(ResultSet rs) throws SQLException {
        ChatMessage m = new ChatMessage();
        m.setMessageId(rs.getInt("message_id"));
        m.setConversationId(rs.getInt("conversation_id"));
        m.setSenderId(rs.getInt("sender_id"));
        m.setSenderName(rs.getString("full_name"));
        m.setContent(rs.getString("content"));
        m.setSentAt(rs.getTimestamp("sent_at").toLocalDateTime());
        return m;
    }

    private static int percent(double total, double price) {
        return price <= 0 ? 0 : (int) Math.round(total * 100.0 / price);
    }

    private static String firstName(String fullName) {
        return fullName.trim().split("\\s+")[0];
    }
}
