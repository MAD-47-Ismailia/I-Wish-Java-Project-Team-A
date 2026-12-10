
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 *
 * @author engmg
 */
public class DatabaseConnection {
    private static final String URL =
            "jdbc:mysql://localhost:3306/iwish_db";

    private static final String USER = "root";

    private static final String PASSWORD = "root";

    public static Connection getConnection()
            throws SQLException {

        return DriverManager.getConnection(
                URL, USER, PASSWORD
        );
    }
    
    public static void main(String[] args) {

        try {
            Connection con = DatabaseConnection.getConnection();
            System.out.println("Connected to I-Wish Database!");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
