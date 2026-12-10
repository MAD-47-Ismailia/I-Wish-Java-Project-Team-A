/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.utils;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 *
 * @author ok
 */
public class SocketManager {
private static final SocketManager INSTANCE = new SocketManager();

    private Socket socket;
    private RequestHandler requestHandler;

    private SocketManager() {
    }

    public static SocketManager getInstance() {
        return INSTANCE;
    }

    public synchronized void connect() throws IOException {

        if (isConnected()) {
            return;
        }

        disconnect();

        Socket newSocket = new Socket();

        newSocket.connect(
            new InetSocketAddress(
                ServerConfig.SERVER_HOST,
                ServerConfig.SERVER_PORT
            ),
            5000
        );

        try {
            RequestHandler newHandler = new RequestHandler(newSocket);

            socket = newSocket;
            requestHandler = newHandler;

        } catch (IOException ex) {
            newSocket.close();
            throw ex;
        }
    }

    public synchronized RequestHandler getRequestHandler() {

        if (!isConnected() || requestHandler == null) {
            throw new IllegalStateException(
                "Server connection is not available"
            );
        }

        return requestHandler;
    }

    public synchronized boolean isConnected() {
        return socket != null
            && socket.isConnected()
            && !socket.isClosed();
    }

    public synchronized void disconnect() {

        if (requestHandler != null) {
            try {
                requestHandler.close();
            } catch (IOException ignored) {
            }
        } else if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }

        requestHandler = null;
        socket = null;
    }
}
