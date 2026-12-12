
package com.mycompany.iwish.database.DashboardService;

import com.mycompany.iwish.utils.JsonResponseHandler;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.sql.SQLException;

public class DashboardHandler {

    private final DashboardService service = new DashboardService();

    // Method 1: Returns DashboardData
    public DashboardService.DashboardData getDashboard(int myId)
            throws SQLException {

        return service.load(myId);
    }

    // Method 2: Returns JSON String
    public String getDashboardJson(int myId) {

        try {
            DashboardService.DashboardData d = service.load(myId);

            Map<String, Object> data = new LinkedHashMap<>();

            data.put("userName", d.userName);
            data.put("profilePicture", d.profilePicture);
            data.put("friendsCount", d.friendsCount);
            data.put("wishesCount", d.wishesCount);
            data.put("totalContributed", d.totalContributed);
            data.put("unreadNotifications", d.unreadNotifications);
            data.put("friendNames", d.friendNames);
            List<Map<String, Object>> friends = new ArrayList<>(d.friends.size());
            for (DashboardService.FriendPreview fp : d.friends) {
                Map<String, Object> fMap = new LinkedHashMap<>();
                fMap.put("userId", fp.userId);
                fMap.put("fullName", fp.fullName);
                fMap.put("profilePicture", fp.profilePicture);
                friends.add(fMap);
            }
            data.put("friends", friends);
            data.put("upcomingBirthday", toMap(d.upcomingBirthday));

            return JsonResponseHandler.success("Dashboard loaded.", data);

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error("Failed to load dashboard.");
        }
    }

    private Map<String, Object> toMap(DashboardService.UpcomingBirthday b) {
        if (b == null) {
            return null;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("userId", b.userId);
        map.put("fullName", b.fullName);
        map.put("month", b.month);
        map.put("day", b.day);
        map.put("daysUntil", b.daysUntil);
        map.put("wishesCount", b.wishesCount);
        return map;
    }
}