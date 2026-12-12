package com.mycompany.iwish.database.chat;

import com.mycompany.iwish.database.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * All SQL the chat screen needs to show and send messages.
 * This class only talks to the database: the rules (who may read, who may
 * send) are checked by the caller (the chat handler).
 */
public class ChatDAO {

    public static final String DIRECT = "DIRECT";
    public static final String GROUP = "GROUP";
    
        // ------------------------------------------------------------ create

    /**
     * Ensures a DIRECT conversation exists between userA and userB, creating
     * the Conversations row and both Conversation_Participants rows if needed.
     */
    public int ensureDirectConversation(int userA, int userB) throws SQLException {
        if (userA == userB) {
            throw new IllegalArgumentException("Cannot create a direct conversation with yourself.");
        }
        String findSql =
            "SELECT c.conversation_id "
            + "FROM Conversations c "
            + "JOIN Conversation_Participants p1 ON p1.conversation_id = c.conversation_id AND p1.user_id = ? "
            + "JOIN Conversation_Participants p2 ON p2.conversation_id = c.conversation_id AND p2.user_id = ? "
            + "WHERE c.type = 'DIRECT' "
            + "LIMIT 1";
        String insertConvSql = "INSERT INTO Conversations (wish_id, type, title) VALUES (NULL, ?, NULL)";
        String insertPartSql = "INSERT INTO Conversation_Participants (conversation_id, user_id) VALUES (?, ?)";

        try (Connection con = DatabaseConnection.getConnection()) {
            try (PreparedStatement findPs = con.prepareStatement(findSql)) {
                findPs.setInt(1, userA);
                findPs.setInt(2, userB);
                try (ResultSet rs = findPs.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }

            boolean previousAutoCommit = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                int conversationId;
                try (PreparedStatement convPs = con.prepareStatement(insertConvSql, Statement.RETURN_GENERATED_KEYS)) {
                    convPs.setString(1, DIRECT);
                    convPs.executeUpdate();
                    try (ResultSet keys = convPs.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Conversation was inserted but no conversation_id was returned.");
                        }
                        conversationId = keys.getInt(1);
                    }
                }

                try (PreparedStatement partPs = con.prepareStatement(insertPartSql)) {
                    partPs.setInt(1, conversationId);
                    partPs.setInt(2, userA);
                    partPs.addBatch();
                    partPs.setInt(1, conversationId);
                    partPs.setInt(2, userB);
                    partPs.addBatch();
                    partPs.executeBatch();
                }

                con.commit();
                return conversationId;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(previousAutoCommit);
            }
        }
    }

    /** Finds or creates a wish group for a contributor and synchronizes contributor memberships. */
    public ConversationSummary ensureSecretGiftConversation(int userId, int wishId)
            throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            boolean previousAutoCommit = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                int ownerId;
                String itemName;
                try (PreparedStatement wish = con.prepareStatement(
                        "SELECT w.user_id, i.name FROM Wishes w "
                        + "JOIN Items i ON i.item_id = w.item_id WHERE w.wish_id = ?")) {
                    wish.setInt(1, wishId);
                    try (ResultSet rs = wish.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("This wish could not be found.");
                        }
                        ownerId = rs.getInt("user_id");
                        itemName = rs.getString("name");
                    }
                }

                if (ownerId == userId) {
                    try (PreparedStatement removeOwner = con.prepareStatement(
                            "DELETE cp FROM Conversation_Participants cp "
                            + "JOIN Conversations c ON c.conversation_id = cp.conversation_id "
                            + "WHERE c.wish_id = ? AND c.type = 'GROUP' AND cp.user_id = ?")) {
                        removeOwner.setInt(1, wishId);
                        removeOwner.setInt(2, userId);
                        removeOwner.executeUpdate();
                    }
                    con.commit();
                    throw new IllegalArgumentException(
                            "The wish owner cannot access its Secret Gift chat.");
                }
                try (PreparedStatement eligible = con.prepareStatement(
                        "SELECT 1 FROM Contributions WHERE wish_id = ? "
                        + "AND contributor_id = ? AND contributor_id <> ? LIMIT 1")) {
                    eligible.setInt(1, wishId);
                    eligible.setInt(2, userId);
                    eligible.setInt(3, ownerId);
                    try (ResultSet rs = eligible.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException(
                                    "Only a contributor to this Wish can open its Secret Gift chat.");
                        }
                    }
                }

                // UNIQUE(wish_id) makes this an atomic find-or-create under concurrent opens.
                try (PreparedStatement upsert = con.prepareStatement(
                        "INSERT INTO Conversations (wish_id, type, title) VALUES (?, 'GROUP', ?) "
                        + "ON DUPLICATE KEY UPDATE conversation_id = LAST_INSERT_ID(conversation_id)")) {
                    upsert.setInt(1, wishId);
                    upsert.setString(2, "Secret gift · " + itemName);
                    upsert.executeUpdate();
                }

                int conversationId;
                String type;
                String title;
                try (PreparedStatement find = con.prepareStatement(
                        "SELECT conversation_id, type, title FROM Conversations "
                        + "WHERE wish_id = ? FOR UPDATE")) {
                    find.setInt(1, wishId);
                    try (ResultSet rs = find.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Secret Gift conversation could not be initialized.");
                        }
                        conversationId = rs.getInt("conversation_id");
                        type = rs.getString("type");
                        title = rs.getString("title");
                    }
                }
                if (!GROUP.equals(type)) {
                    throw new SQLException("The wish is linked to a non-group conversation.");
                }

                // Clean memberships written by the former owner-inclusive behavior.
                try (PreparedStatement removeOwner = con.prepareStatement(
                        "DELETE FROM Conversation_Participants "
                        + "WHERE conversation_id = ? AND user_id = ?")) {
                    removeOwner.setInt(1, conversationId);
                    removeOwner.setInt(2, ownerId);
                    removeOwner.executeUpdate();
                }

                // INSERT IGNORE and the participant primary key prevent duplicates;
                // existing contributor memberships are preserved.
                try (PreparedStatement participants = con.prepareStatement(
                        "INSERT IGNORE INTO Conversation_Participants (conversation_id, user_id) "
                        + "SELECT ?, contributor_id FROM Contributions "
                        + "WHERE wish_id = ? AND contributor_id <> ?")) {
                    participants.setInt(1, conversationId);
                    participants.setInt(2, wishId);
                    participants.setInt(3, ownerId);
                    participants.executeUpdate();
                }

                con.commit();
                ConversationSummary summary = new ConversationSummary();
                summary.setConversationId(conversationId);
                summary.setType(GROUP);
                summary.setWishId(wishId);
                summary.setTitle(title == null ? "Secret gift · " + itemName : title);
                return summary;
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(previousAutoCommit);
            }
        }
    }

    /** Synchronizes chats only for wishes to which this user contributed. */
    private void ensureSecretGiftConversationsForUser(int userId) throws SQLException {
        List<Integer> wishIds = new ArrayList<>();
        String sql = "SELECT DISTINCT c.wish_id FROM Contributions c "
                + "JOIN Wishes w ON w.wish_id = c.wish_id "
                + "WHERE c.contributor_id = ? AND w.user_id <> c.contributor_id";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    wishIds.add(rs.getInt("wish_id"));
                }
            }
        }
        for (int wishId : wishIds) {
            ensureSecretGiftConversation(userId, wishId);
        }
    }

    /** Removes former Wish-owner memberships without touching conversations or messages. */
    private void removeWishOwnersFromSecretGroups() throws SQLException {
        String sql = "DELETE cp FROM Conversation_Participants cp "
                + "JOIN Conversations c ON c.conversation_id = cp.conversation_id "
                + "JOIN Wishes w ON w.wish_id = c.wish_id "
                + "WHERE c.type = 'GROUP' AND cp.user_id = w.user_id";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    /** Returns the Wish linked to a Secret Gift group, or null for non-secret conversations. */
    public Integer getSecretGiftWishId(int conversationId) throws SQLException {
        String sql = "SELECT wish_id FROM Conversations WHERE conversation_id = ? "
                + "AND type = 'GROUP' AND wish_id IS NOT NULL";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("wish_id") : null;
            }
        }
    }

    /** Checks current contribution eligibility independently of participant rows. */
    public boolean isSecretGiftContributor(int wishId, int userId) throws SQLException {
        String sql = "SELECT 1 FROM Contributions c "
                + "JOIN Wishes w ON w.wish_id = c.wish_id "
                + "WHERE c.wish_id = ? AND c.contributor_id = ? "
                + "AND c.contributor_id <> w.user_id LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, wishId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
    
    

    private static final String MESSAGE_SELECT =
            "SELECT m.message_id, m.conversation_id, m.sender_id, u.full_name, u.profile_picture, m.content, m.sent_at "
            + "FROM Messages m JOIN Users u ON u.user_id = m.sender_id ";

    // ------------------------------------------------------------ sidebar

    /* Friends tab: the user's direct chats, newest activity first. */
    public List<ConversationSummary> getDirectConversations(int userId) throws SQLException {
        String sql =
            "SELECT c.conversation_id, u.user_id AS other_id, u.full_name, u.profile_picture, "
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
                    s.setOtherProfilePicture(rs.getString("profile_picture"));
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

    /* Secret gifts tab: one shared wish group per wish the user contributed to. */
    public List<ConversationSummary> getGiftGroups(int userId) throws SQLException {
        removeWishOwnersFromSecretGroups();
        ensureSecretGiftConversationsForUser(userId);
        String sql =
            "SELECT c.conversation_id, COALESCE(c.title, CONCAT('Secret gift · ', i.name)) AS title, "
            + "w.wish_id, ow.full_name AS owner_name, "
            + "  i.name AS item_name, i.price, "
            + "  COALESCE((SELECT SUM(amount) FROM Contributions WHERE wish_id = w.wish_id), 0) AS total, "
            + "  (SELECT COUNT(DISTINCT contributor_id) FROM Contributions WHERE wish_id = w.wish_id) AS friends "
            + "FROM Conversations c "
            + "JOIN Conversation_Participants me ON me.conversation_id = c.conversation_id AND me.user_id = ? "
            + "JOIN Wishes w ON w.wish_id = c.wish_id "
            + "JOIN Users ow ON ow.user_id = w.user_id "
            + "JOIN Items i ON i.item_id = w.item_id "
            + "WHERE c.type = 'GROUP' AND w.user_id <> ? "
            + "AND EXISTS (SELECT 1 FROM Contributions eligible "
            + "WHERE eligible.wish_id = w.wish_id AND eligible.contributor_id = ? "
            + "AND eligible.contributor_id <> w.user_id) "
            + "ORDER BY c.conversation_id";

        List<ConversationSummary> list = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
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
            + "  i.name AS item_name, i.image_path AS item_image, i.price, "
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
                g.setItemImage(rs.getString("item_image"));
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

    // ------------------------------------------------------------ checks (used by the handler)

    public boolean isParticipant(int conversationId, int userId) throws SQLException {
        return exists("SELECT 1 FROM Conversation_Participants WHERE conversation_id = ? AND user_id = ?",
                conversationId, userId);
    }

    /* True if this user is the owner of the wish behind the gift group. */
    public boolean isGiftOwner(int conversationId, int userId) throws SQLException {
        return exists("SELECT 1 FROM Conversations c JOIN Wishes w ON w.wish_id = c.wish_id "
                + "WHERE c.conversation_id = ? AND w.user_id = ?", conversationId, userId);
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

    // ------------------------------------------------------------ helpers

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
        m.setSenderProfilePicture(rs.getString("profile_picture"));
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
