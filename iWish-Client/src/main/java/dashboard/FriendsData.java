package dashboard;

import java.util.ArrayList;
import java.util.List;

/** In-memory cache for the Friends screen. Starts empty. */
public final class FriendsData {

    private FriendsData() {}

    // ===== Sidebar =====
    public static int SIDEBAR_NOTIFICATIONS = 0;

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

    // ===== Cache =====
    public static final List<Friend> FRIENDS = new ArrayList<>();
    public static final List<FriendRequest> REQUESTS = new ArrayList<>();

    // ===== Cache operations =====
    public static void addFriend(Friend friend) {
        FRIENDS.add(friend);
    }

    public static void removeFriend(Friend friend) {
        FRIENDS.remove(friend);
    }

    public static void addRequest(FriendRequest request) {
        REQUESTS.add(request);
        SIDEBAR_NOTIFICATIONS = REQUESTS.size();
    }

    /** Use for both accept and decline. */
    public static void removeRequest(FriendRequest request) {
        REQUESTS.remove(request);
        SIDEBAR_NOTIFICATIONS = REQUESTS.size();
    }

    /** Call on logout. */
    public static void clear() {
        FRIENDS.clear();
        REQUESTS.clear();
        SIDEBAR_NOTIFICATIONS = 0;
    }
}