/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;
import java.util.concurrent.atomic.AtomicInteger;


public class ClientHandler extends Thread {

    // every connected client (will be used later to push messages to other users)
    static Vector<ClientHandler> clients = new Vector<ClientHandler>();

    /// client
    private static final AtomicInteger NEXT_ID = new AtomicInteger(1);
    private final ServerListener listener;
    private final int clientId = NEXT_ID.getAndIncrement();
    private final LocalDateTime connectedAt = LocalDateTime.now();
    private final String address;

    // routes each request line to the right feature handler
    private final RequestRouter router = new RequestRouter();

    Socket socket;
    BufferedReader reader;
    PrintWriter writer;

    public ClientHandler(Socket socket, ServerListener listener) {
        this.socket = socket;
        this.listener = listener;
        this.address = socket.getInetAddress().getHostAddress();
        try {
            // UTF-8 on both sides so Arabic text survives
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        } catch (IOException ex) {
            System.out.println("Could not open streams: " + ex.getMessage());
            return;
        }
        clients.add(this);
        if (listener != null) listener.onClientConnected(this);
        start();
    }

    public int getClientId() { return clientId; }
    public String getAddress() { return address; }
    public LocalDateTime getConnectedAt() { return connectedAt; }

    public String getUserName() {
        Integer id = router.getSessionUserId();
        return id == null ? "Guest" : "User #" + id;
    }

    public void disconnect() {
        try { socket.close(); } catch (IOException ignored) { }
    }

    @Override
    public void run() {
        System.out.println("Client connected: " + socket.getRemoteSocketAddress());
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                send(handle(line));
                if (listener != null) {
//                    listener.onRequestHandled(this, line);
                    listener.onClientUserChanged(this);
                }
            }
        } catch (IOException ex) {
            System.out.println("Client lost: " + ex.getMessage());
        } finally {
            clients.remove(this);
            if (listener != null) listener.onClientDisconnected(this);
            System.out.println("Client disconnected: " + socket.getRemoteSocketAddress());
            try {
                socket.close();
            } catch (IOException ignored) { }
        }
    }

    /**
     * Takes one request line (JSON) and returns one response line (JSON).
     * The RequestRouter decides which feature handler runs.
     */
    String handle(String line) {
        return router.route(line);
    }

    /* Synchronized so two threads never write into the same line. */
    synchronized void send(String message) {
        writer.println(message);
    }
    
    public static List<ClientHandler> getClients() {
    return new ArrayList<>(clients);
}

    public Integer getUserId() {
        return router.getSessionUserId();
    }
}