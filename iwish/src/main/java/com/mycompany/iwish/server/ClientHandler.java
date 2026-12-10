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
import java.util.Vector;

public class ClientHandler extends Thread {

    // every connected client (will be used later to push messages to other users)
    static Vector<ClientHandler> clients = new Vector<ClientHandler>();

    // routes each request line to the right feature handler
    private final RequestRouter router = new RequestRouter();

    Socket socket;
    BufferedReader reader;
    PrintWriter writer;

    public ClientHandler(Socket socket) {
        this.socket = socket;
        try {
            // UTF-8 on both sides so Arabic text survives
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        } catch (IOException ex) {
            System.out.println("Could not open streams: " + ex.getMessage());
            return;
        }
        clients.add(this);
        start();
    }

    @Override
    public void run() {
        System.out.println("Client connected: " + socket.getRemoteSocketAddress());
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                String response = handle(line);
                send(response);
            }
        } catch (IOException ex) {
        } finally {
            clients.remove(this);
            System.out.println("Client disconnected: " + socket.getRemoteSocketAddress());
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    /**
     * Takes one request line (JSON) and returns one response line (JSON). The
     * RequestRouter decides which feature handler runs.
     */
    String handle(String line) {
        return router.route(line);
    }

    /* Synchronized so two threads never write into the same line. */
    synchronized void send(String message) throws IOException {
        writer.println(message);
        if (writer.checkError()) {
            throw new IOException("Could not send the TCP response");
        }
    }
}
