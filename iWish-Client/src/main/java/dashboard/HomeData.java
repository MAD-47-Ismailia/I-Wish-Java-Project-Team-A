package dashboard;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** In-memory cache for the Home screen. Starts empty. */
public final class HomeData {

    private HomeData() {}

    // ===== User =====
    public static String USER_FULL_NAME = "";
    public static String USER_INITIALS  = "";
    public static String USER_FIRST     = "";

    // ===== Banner (today's date) =====
    public static String BANNER_DATE = today();

    // ===== Stats =====
    public static int    WISHLIST_COUNT = 0;
    public static int    FRIENDS_COUNT  = 0;
    public static String TOTAL_GIVEN    = "EGP0";

    // ===== Coming up soon =====
    public static String UPCOMING_MONTH = "";
    public static String UPCOMING_DAY   = "";
    public static String BIRTHDAY_OWNER = "";
    public static String BIRTHDAY_IN    = "";
    public static int    BIRTHDAY_IDEAS = 0;

    // ===== Friends =====
    public static final class Friend {
        private final String name, initials, initialsColor, avatarBg, status, profilePicture;
        private final boolean online;
        private final int namePad;

        public Friend(String name, String initials, String initialsColor,
                      String avatarBg, String status, boolean online, int namePad) {
            this(name, initials, initialsColor, avatarBg, status, online, namePad, null);
        }

        public Friend(String name, String initials, String initialsColor,
                      String avatarBg, String status, boolean online, int namePad,
                      String profilePicture) {
            this.name = name;
            this.initials = initials;
            this.initialsColor = initialsColor;
            this.avatarBg = avatarBg;
            this.status = status;
            this.online = online;
            this.namePad = namePad;
            this.profilePicture = profilePicture;
        }

        public String name()           { return name; }
        public String initials()       { return initials; }
        public String initialsColor()  { return initialsColor; }
        public String avatarBg()       { return avatarBg; }
        public String status()         { return status; }
        public boolean online()        { return online; }
        public int namePad()           { return namePad; }
        public String profilePicture() { return profilePicture; }
    }

    public static final List<Friend> FRIENDS = new ArrayList<>();

    // ===== Cache operations =====
    public static void setUser(String fullName, String first, String initials) {
        USER_FULL_NAME = fullName;
        USER_FIRST = first;
        USER_INITIALS = initials;
    }

    public static void addFriend(Friend friend) {
        FRIENDS.add(friend);
        FRIENDS_COUNT = FRIENDS.size();
    }

    public static void setUpcoming(String month, String day, String owner,
                                   String in, int ideas) {
        UPCOMING_MONTH = month;
        UPCOMING_DAY = day;
        BIRTHDAY_OWNER = owner;
        BIRTHDAY_IN = in;
        BIRTHDAY_IDEAS = ideas;
    }

    public static boolean hasUpcoming() {
        return !BIRTHDAY_OWNER.isEmpty();
    }

    /** Call on logout. */
    public static void clear() {
        setUser("", "", "");
        setUpcoming("", "", "", "", 0);
        FRIENDS.clear();
        FRIENDS_COUNT = 0;
        WISHLIST_COUNT = 0;
        TOTAL_GIVEN = "EGP0";
        BANNER_DATE = today();
    }

    private static String today() {
        return LocalDate.now()
                .format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH))
                .toUpperCase(Locale.ENGLISH);
    }
}