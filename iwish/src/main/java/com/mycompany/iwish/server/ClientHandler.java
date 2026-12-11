
package com.mycompany.iwish.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class ClientHandler extends Thread {

    // userId -> all active connections belonging to this user
    private static final ConcurrentMap<Integer, Set<ClientHandler>> clients =
            new ConcurrentHashMap<>();

    private final Socket socket;
    private final RequestRouter router = new RequestRouter();

    private BufferedReader reader;
    private PrintWriter writer;

    private volatile Integer registeredUserId;

    public ClientHandler(Socket socket) {

        this.socket = socket;

        try {
            reader = new BufferedReader(
                    new InputStreamReader(
                            socket.getInputStream(),
                            StandardCharsets.UTF_8
                    )
            );

            writer = new PrintWriter(
                    new OutputStreamWriter(
                            socket.getOutputStream(),
                            StandardCharsets.UTF_8
                    ),
                    true
            );

        } catch (IOException ex) {
            System.out.println("Could not open streams: " + ex.getMessage());
            closeConnection();
            return;
        }

        start();
    }

    @Override
    public void run() {

        System.out.println("Client connected: " + socket.getRemoteSocketAddress());

        try {
            String line;

            while ((line = reader.readLine()) != null) {

                String response = router.route(line);

                // First return the normal response to the sender.
                send(response);

                // Then update the user's registered connection.
                updateRegistration();
            }

        } catch (IOException ex) {

            System.out.println("Client lost: " + ex.getMessage());

        } finally {

            unregisterUser();
            closeConnection();

            System.out.println("Client disconnected: " + socket.getRemoteSocketAddress());
        }
    }

    private void updateRegistration() {

        Integer newUserId = router.getSessionUserId();

        if (newUserId != null && newUserId <= 0) {
            newUserId = null;
        }

        if (newUserId != null && newUserId.equals(registeredUserId)) {
            return;
        }

        unregisterUser();

        if (newUserId != null) {

            registeredUserId = newUserId;

            clients.computeIfAbsent(
                    newUserId,
                    id -> ConcurrentHashMap.newKeySet()
            ).add(this);

            System.out.println("Registered connected user: " + newUserId);
        }
    }

    private void unregisterUser() {

        Integer oldUserId = registeredUserId;

        if (oldUserId == null) {
            return;
        }

        registeredUserId = null;

        Set<ClientHandler> connections = clients.get(oldUserId);

        if (connections != null) {
            connections.remove(this);

            if (connections.isEmpty()) {
                clients.remove(oldUserId, connections);
            }
        }
    }

    // Send an event to every active connection belonging to a user.
    public static void sendEventToUser(int userId, String event) {

        Set<ClientHandler> connections = clients.get(userId);

        if (connections == null) {
            return;
        }

        for (ClientHandler client : connections) {
            client.send(event);
        }
    }

    // All writes to this connection must go through this method.
    synchronized void send(String message) {

        if (writer == null || socket.isClosed()) {
            return;
        }

        writer.println(message);

        if (writer.checkError()) {
            System.out.println("Failed to send data to " + socket.getRemoteSocketAddress());
        }
    }

    private void closeConnection() {

        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}
