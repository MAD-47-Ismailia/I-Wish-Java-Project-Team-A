/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dashboard;



import java.util.List;

public final class HomeData {

    private HomeData() {}

    // ===== User =====
    public static final String USER_FULL_NAME = "Jamie Rivera";
    public static final String USER_INITIALS  = "JR";
    public static final String USER_FIRST     = "Jamie";

    // ===== Banner =====
    public static final String BANNER_DATE = "TUESDAY, NOVEMBER 17";

    // ===== Stats =====
    public static final int    WISHLIST_COUNT = 4;
    public static final int    FRIENDS_COUNT  = 5;
    public static final String TOTAL_GIVEN    = "EGP419";

    // ===== Coming up soon =====
    public static final String UPCOMING_MONTH = "DEC";
    public static final String UPCOMING_DAY   = "29";
    public static final String BIRTHDAY_OWNER = "Sophie";
    public static final String BIRTHDAY_IN    = "12 days";
    public static final int    BIRTHDAY_IDEAS = 4;

    // ===== Friends =====
    // namePad = الـ padding اليمين بعد الاسم (عشان الـ status يفضل في نفس مكانه بالظبط زي التصميم الأصلي)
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

    public static final List<Friend> FRIENDS = List.of(
        new Friend("Sophie Chen",  "SC", "#735C7C", "#EFE7FF", "Online",   true,  124),
        new Friend("Marcus Lee",   "ML", "#547463", "#EFE7FF", "Recently", false, 122),
        new Friend("Ava Williams", "AW", "#956B4D", "#E7DDF8", "Online",   true,  124),
        new Friend("Noah Patel",   "NP", "#5C7385", "#EFE7FF", "Recently", false, 125)
    );
}