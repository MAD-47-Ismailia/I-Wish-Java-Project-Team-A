package com.mycompany.iwish.server;

import com.mycompany.iwish.storage.FileStorageService;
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
    private ServerListener listener;

    public synchronized void start(Consumer<String> logger)
            throws IOException {

        start(PORT, logger);
    }

    public synchronized void start(int port, Consumer<String> logger, ServerListener listener)
            throws IOException {

        this.listener = listener;
        start(port, logger);
    }

    public synchronized void start(
            int port,
            Consumer<String> logger
    ) throws IOException {

        if (serverSocket != null && !serverSocket.isClosed()) {
            throw new IllegalStateException("Server is already running");
        }


        FileStorageService.getInstance().ensureDirectories();


        ServerSocket listening = new ServerSocket(port);
        serverSocket = listening;

        Thread acceptThread = new Thread(
            () -> acceptLoop(listening, logger),
            "server-accept"
        );

        acceptThread.setDaemon(true);
        acceptThread.start();

        logger.accept("Server started on port " + port);
    }

    private void acceptLoop(
            ServerSocket listening,
            Consumer<String> logger
    ) {

        while (!listening.isClosed()) {

            Socket socket;

            try {
                socket = listening.accept();

            } catch (IOException ex) {

                if (!listening.isClosed()) {
                    logger.accept(
                        "Server stopped accepting: " + ex.getMessage()
                    );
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

            logger.accept(
                "New connection from "
                + socket.getInetAddress().getHostAddress()
            );

            try {
                new ClientHandler(socket, listener);

            } catch (Exception ex) {

                logger.accept(
                    "Client error: " + ex.getMessage()
                );

                closeQuietly(socket);
            }
        }
    }

    public synchronized void stop() {

        closeQuietly(serverSocket);

        for (Socket socket : sockets) {
            closeQuietly(socket);
        }

        sockets.clear();
        serverSocket = null;
    }

    private static void closeQuietly(Closeable closeable) {

        if (closeable == null) {
            return;
        }

        try {
            closeable.close();

        } catch (IOException ignored) {
        }
    }
}