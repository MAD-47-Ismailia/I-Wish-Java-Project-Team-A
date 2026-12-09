/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.DashboardService;

/**
 *
 * @author COMPUMARTS
 */

import com.mycompany.iwish.database.Dashboard.DashboardService;
import java.sql.SQLException;

public class DashboardHandler {

    private final DashboardService service = new DashboardService();

    public DashboardService.DashboardData getDashboard(int myId) throws SQLException {
        return service.load(myId);
    }
}