package dashboard;

import java.util.List;

public final class FriendsData {

    private FriendsData() {}

    // ===== Sidebar =====
    public static final int SIDEBAR_NOTIFICATIONS = 1;

    // ===== Models =====
    public static final class Friend {
        private final String name, initials, tone, since;
        private final boolean online;
        private final int wishes;

        public Friend(String name, String initials, String tone,
                      boolean online, int wishes, String since) {
            this.name = name;
            this.initials = initials;
            this.tone = tone;
            this.online = online;
            this.wishes = wishes;
            this.since = since;
        }

        public String name()     { return name; }
        public String initials() { return initials; }
        public String tone()     { return tone; }
        public boolean online()  { return online; }
        public int wishes()      { return wishes; }
        public String since()    { return since; }
    }

    public static final class FriendRequest {
        private final String name, initials, initialsColor, avatarBg, message;

        public FriendRequest(String name, String initials, String initialsColor,
                             String avatarBg, String message) {
            this.name = name;
            this.initials = initials;
            this.initialsColor = initialsColor;
            this.avatarBg = avatarBg;
            this.message = message;
        }

        public String name()          { return name; }
        public String initials()      { return initials; }
        public String initialsColor() { return initialsColor; }
        public String avatarBg()      { return avatarBg; }
        public String message()       { return message; }
    }

    // ===== Friends =====
    public static final List<Friend> FRIENDS = List.of(
        new Friend("Sophie Chen",  "SC", "purple", true,  4, "Friends since this year"),
        new Friend("Marcus Lee",   "ML", "green",  false, 4, "Friends since this year"),
        new Friend("Ava Williams", "AW", "gold",   true,  4, "Friends since this year"),
        new Friend("Noah Patel",   "NP", "purple", false, 4, "Friends since this year"),
        new Friend("Maya Johnson", "MJ", "rose",   false, 4, "Friends since this year")
    );

    // ===== Friend requests =====
    public static final List<FriendRequest> REQUESTS = List.of(
        new FriendRequest("Olivia Martin", "OM", "#8A6D1F", "#F3E6B8", "Would love to be friends"),
        new FriendRequest("Ethan Brooks",  "EB", "#6B5B95", "#EFE7FF", "Would love to be friends")
    );
}