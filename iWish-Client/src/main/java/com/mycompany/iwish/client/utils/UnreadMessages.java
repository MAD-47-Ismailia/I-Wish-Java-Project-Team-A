/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.utils;
import java.util.function.Consumer;

/**
 *
 * @author ok
 */
public class UnreadMessages {
    private static boolean unread;
    private static Consumer<Boolean> listener;   // the sidebar that is on screen now

    private UnreadMessages() { }

    public static boolean hasUnread() {
        return unread;
    }

    public static void setListener(Consumer<Boolean> sidebarListener) {
        listener = sidebarListener;
    }

    public static void markUnread() {
        set(true);
    }

    public static void clear() {
        set(false);
    }

    private static void set(boolean value) {
        unread = value;
        if (listener != null) {
            listener.accept(value);
        }
    }
}
