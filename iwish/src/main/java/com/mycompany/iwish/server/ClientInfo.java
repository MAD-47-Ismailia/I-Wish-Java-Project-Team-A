/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.server;

import java.time.LocalDateTime;

/**
 * A client currently connected to the server (live socket connection, not a database row).
 * disconnectAction should close that client's socket.
 */
public class ClientInfo {

    private final int id;
    private final String userName;
    private final String address;
    private final LocalDateTime connectedAt;
    private final String status;
    private final Runnable disconnectAction;

    public ClientInfo(int id, String userName, String address,
                      LocalDateTime connectedAt, String status, Runnable disconnectAction) {
        this.id = id;
        this.userName = userName;
        this.address = address;
        this.connectedAt = connectedAt;
        this.status = status;
        this.disconnectAction = disconnectAction;
    }

    public int getId() { return id; }
    public String getUserName() { return userName; }
    public String getAddress() { return address; }
    public LocalDateTime getConnectedAt() { return connectedAt; }
    public String getStatus() { return status; }

    public void disconnect() {
        if (disconnectAction != null) {
            disconnectAction.run();
        }
    }
}