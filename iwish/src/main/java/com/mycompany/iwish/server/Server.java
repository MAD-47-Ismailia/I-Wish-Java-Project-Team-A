package com.mycompany.iwish.server;

import java.io.Closeable;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

public class Server {

    public static final int PORT = 5005;

    private ServerSocket serverSocket;
    private final Set<Socket> sockets = new HashSet<>();

    /** Opens the port and returns immediately; clients are accepted in the background. */
    public synchronized void start(int port, Consumer<String> logger) throws IOException {
        ServerSocket listening = new ServerSocket(port);
        serverSocket = listening;

        Thread acceptThread = new Thread(() -> acceptLoop(listening, logger), "server-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptLoop(ServerSocket listening, Consumer<String> logger) {
        while (!listening.isClosed()) {
            Socket socket;
            try {
                socket = listening.accept();
            } catch (IOException ex) {
                // Closing the socket from stop() also lands here, and that is not an error.
                if (!listening.isClosed()) {
                    logger.accept("Server stopped accepting: " + ex.getMessage());
                }
                return;
            }

            synchronized (this) {
                if (listening.isClosed()) {
                    closeQuietly(socket);
                    return;
                }
                sockets.removeIf(Socket::isClosed);
                sockets.add(socket);
            }

            logger.accept("New connection from " + socket.getInetAddress().getHostAddress());
            try {
                new ClientHandler(socket);
            } catch (Exception ex) {
                logger.accept("Client error: " + ex.getMessage());
                closeQuietly(socket);
            }
        }
    }

    public synchronized void stop() {
        closeQuietly(serverSocket);
        sockets.forEach(Server::closeQuietly);
        sockets.clear();
    }

    private static void closeQuietly(Closeable c) {
        if (c == null) return;
        try {
            c.close();
        } catch (IOException ignored) {
        }
    }
}