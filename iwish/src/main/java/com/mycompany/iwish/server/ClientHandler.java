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

/**
 *
 * @author ok
 */
public class ClientHandler extends Thread {

    // every connected client (will be used later to push messages to other users)
    static Vector<ClientHandler> clients = new Vector<ClientHandler>();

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
                send(handle(line));
            }
        } catch (IOException ex) {
            System.out.println("Client lost: " + ex.getMessage());
        } finally {
            clients.remove(this);
            System.out.println("Client disconnected: " + socket.getRemoteSocketAddress());
            try {
                socket.close();
            } catch (IOException ignored) { }
        }
    }

    /**
     * THE ONLY METHOD TO CHANGE: takes one request line, returns one response line.
     * For now it sends the same line back.
     * Example later:  return chatHandler.process(line);
     */
    String handle(String line) {
        return line;
    }

    /* Synchronized so two threads never write into the same line. */
    synchronized void send(String message) {
        writer.println(message);
    }
}
