
package com.mycompany.iwish.database.DashboardService;

import com.mycompany.iwish.utils.JsonResponseHandler;
import java.util.LinkedHashMap;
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
            data.put("friendsCount", d.friendsCount);
            data.put("wishesCount", d.wishesCount);
            data.put("totalContributed", d.totalContributed);
            data.put("unreadNotifications", d.unreadNotifications);
            data.put("friendNames", d.friendNames);

            return JsonResponseHandler.success("Dashboard loaded.", data);

        } catch (SQLException e) {
            e.printStackTrace();
            return JsonResponseHandler.error("Failed to load dashboard.");
        }
    }
}
