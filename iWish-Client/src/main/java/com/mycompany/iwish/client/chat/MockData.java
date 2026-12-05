package com.mycompany.iwish.client.chat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class MockData {

 
    public static boolean EMPTY = false;

    // ---- classes = DB tables ----
    public static class User {
        private final int userId;
        private final String fullName;

        public User(int userId, String fullName) {
            this.userId = userId;
            this.fullName = fullName;
        }

        public int userId() { return userId; }
        public String fullName() { return fullName; }

        public String firstName() {
            return fullName.trim().split("\\s+")[0];
        }

        public String initials() {
            String[] p = fullName.trim().split("\\s+");
            String s = p.length >= 2
                    ? "" + p[0].charAt(0) + p[1].charAt(0)
                    : fullName.substring(0, Math.min(2, fullName.length()));
            return s.toUpperCase();
        }
    }

    public static class Item {
        private final int itemId;
        private final String name;
        private final double price;

        public Item(int itemId, String name, double price) {
            this.itemId = itemId;
            this.name = name;
            this.price = price;
        }

        public int itemId() { return itemId; }
        public String name() { return name; }
        public double price() { return price; }
    }

    public static class Wish {
        private final int wishId;
        private final int userId;
        private final int itemId;
        private final String status;

        public Wish(int wishId, int userId, int itemId, String status) {
            this.wishId = wishId;
            this.userId = userId;
            this.itemId = itemId;
            this.status = status;
        }

        public int wishId() { return wishId; }
        public int userId() { return userId; }
        public int itemId() { return itemId; }
        public String status() { return status; }
    }

    public static class Contribution {
        private final int contributorId;
        private final int wishId;
        private final double amount;

        public Contribution(int contributorId, int wishId, double amount) {
            this.contributorId = contributorId;
            this.wishId = wishId;
            this.amount = amount;
        }

        public int contributorId() { return contributorId; }
        public int wishId() { return wishId; }
        public double amount() { return amount; }
    }

    public static class Conversation {
        private final int conversationId;
        private final Integer wishId;
        private final String type;
        private final String title;
        private final List<Integer> participants;

        public Conversation(int conversationId, Integer wishId, String type,
                            String title, List<Integer> participants) {
            this.conversationId = conversationId;
            this.wishId = wishId;
            this.type = type;
            this.title = title;
            this.participants = participants;
        }

        public int conversationId() { return conversationId; }
        public Integer wishId() { return wishId; }
        public String type() { return type; }
        public String title() { return title; }
        public List<Integer> participants() { return participants; }
        public boolean isSecretGroup() { return "GROUP".equals(type); }
    }

    public static class Message {
        private final int messageId;
        private final int conversationId;
        private final int senderId;
        private final String content;
        private LocalDateTime sentAt;
        private boolean failed;

        public Message(int messageId, int conversationId, int senderId,
                       String content, LocalDateTime sentAt, boolean failed) {
            this.messageId = messageId;
            this.conversationId = conversationId;
            this.senderId = senderId;
            this.content = content;
            this.sentAt = sentAt;
            this.failed = failed;
        }

        public int messageId() { return messageId; }
        public int conversationId() { return conversationId; }
        public int senderId() { return senderId; }
        public String content() { return content; }
        public LocalDateTime sentAt() { return sentAt; }
        public boolean isFailed() { return failed; }

        void markSent(LocalDateTime at) {
            this.failed = false;
            this.sentAt = at;
        }
    }

    public static final int CURRENT_USER_ID = 1;

    private static final Map<Integer, User> users = new LinkedHashMap<>();
    private static final Map<Integer, Item> items = new LinkedHashMap<>();
    private static final Map<Integer, Wish> wishes = new LinkedHashMap<>();
    private static final List<Contribution> contributions = new ArrayList<>();
    private static final List<Conversation> conversations = new ArrayList<>();
    private static final List<Message> messages = new ArrayList<>();
    private static int nextMessageId = 1;

    static {
        users.put(1, new User(1, "Bassel Alaa"));
        users.put(2, new User(2, "Sophie Chen"));
        users.put(3, new User(3, "Marcus Lee"));
        users.put(4, new User(4, "Sarah Adel"));   // the gift owner
        users.put(5, new User(5, "Omar Khaled"));

        items.put(1, new Item(1, "Instax Mini 12 Camera", 100.0));
        wishes.put(1, new Wish(1, 4, 1, "OPEN"));

        // 20 + 17 + 15 = 52% from 3 friends
        contributions.add(new Contribution(2, 1, 20));
        contributions.add(new Contribution(3, 1, 17));
        contributions.add(new Contribution(1, 1, 15));

        conversations.add(new Conversation(1, null, "DIRECT", null, List.of(1, 2)));
        conversations.add(new Conversation(2, null, "DIRECT", null, List.of(1, 3)));
        conversations.add(new Conversation(3, 1, "GROUP", "Birthday Group", List.of(1, 2, 3, 5)));

        LocalDate d = LocalDate.now();
        addMessage(1, 2, "Hey! How are you?", d.atTime(12, 25), false);
        addMessage(1, 1, "I'm doing great! How about you?", d.atTime(12, 27), false);
        addMessage(1, 2, "That sounds lovely, thank you!", d.atTime(12, 30), false);
        addMessage(1, 1, "Are we still meeting tomorrow?", d.atTime(12, 32), true); // failed

        addMessage(2, 3, "Looking forward to catching up.", d.atTime(11, 45), false);

        addMessage(3, 2, "I think a camera is a great idea!", d.atTime(9, 10), false);
        addMessage(3, 3, "Agreed, she'll love it.", d.atTime(9, 14), false);
        addMessage(3, 1, "I chipped in 15, who's next?", d.atTime(9, 20), false);
        addMessage(3, 5, "Count me in tomorrow.", d.atTime(9, 31), false);
    }

    private MockData() {}

    // ---- queries ----
    public static User getUser(int id) { return users.get(id); }

    public static List<Conversation> conversations(boolean secret) {
        if (EMPTY) {
            return new ArrayList<>();
        }
        return conversations.stream()
                .filter(c -> c.isSecretGroup() == secret)
                .collect(Collectors.toList());
    }

    public static List<Message> messagesOf(int conversationId) {
        return messages.stream()
                .filter(m -> m.conversationId() == conversationId)
                .sorted(Comparator.comparing(Message::sentAt))
                .collect(Collectors.toList());
    }

    public static Optional<Message> lastMessage(int conversationId) {
        List<Message> l = messagesOf(conversationId);
        return l.isEmpty() ? Optional.empty() : Optional.of(l.get(l.size() - 1));
    }

    /** For a direct chat: the other participant. */
    public static User otherParticipant(Conversation c) {
        int otherId = c.participants().stream()
                .filter(id -> id != CURRENT_USER_ID).findFirst().orElse(CURRENT_USER_ID);
        return users.get(otherId);
    }

    public static Wish wishOf(Conversation c) {
        return c.wishId() == null ? null : wishes.get(c.wishId());
    }

    public static Item itemOf(Wish w) { return items.get(w.itemId()); }

    public static int fundedPercent(Wish w) {
        double total = contributions.stream()
                .filter(x -> x.wishId() == w.wishId())
                .mapToDouble(Contribution::amount).sum();
        return (int) Math.round(total * 100.0 / itemOf(w).price());
    }

    public static int friendsIn(Wish w) {
        return (int) contributions.stream()
                .filter(x -> x.wishId() == w.wishId())
                .map(Contribution::contributorId).distinct().count();
    }

    // ---- commands ----
    private static Message addMessage(int convId, int senderId, String content,
                                      LocalDateTime at, boolean failed) {
        Message m = new Message(nextMessageId++, convId, senderId, content, at, failed);
        messages.add(m);
        return m;
    }

    /**
     * Simulates sending. For testing: a message starting with "/fail"
     * is saved as failed so you can see the error + Retry UI.
     */
    public static Message send(int convId, int senderId, String content) {
        boolean fail = content.startsWith("/fail");
        return addMessage(convId, senderId, content, LocalDateTime.now(), fail);
    }

    /** Simulates a successful retry. */
    public static void retry(Message m) {
        m.markSent(LocalDateTime.now());
    }
}