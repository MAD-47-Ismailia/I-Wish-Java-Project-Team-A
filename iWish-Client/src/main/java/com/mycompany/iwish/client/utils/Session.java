/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.utils;

/**
 *
 * @author ghadaabdelrahman
 */

// Holds the logged-in user's data on the client, for display only.
// The server is the real source of truth (it keeps its own session per connection).
public class Session {

    private static Integer userId;
    private static String fullName;
    private static String email;

    private Session() {
    }

    public static void set(int id, String name, String mail) {
        userId = id;
        fullName = name;
        email = mail;
    }

    public static void clear() {
        userId = null;
        fullName = null;
        email = null;
    }

    public static boolean isLoggedIn() {
        return userId != null;
    }

    public static int getUserId() {
        if (userId == null) {
            throw new IllegalStateException("No user is logged in.");
        }
        return userId;
    }

    public static String getFullName() {
        return fullName;
    }

    public static String getEmail() {
        return email;
    }
}
