package com.mycompany.iwish.server;

import com.mycompany.iwish.storage.FileStorageService;
import com.mycompany.iwish.utils.JsonResponseHandler;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

public class ClientHandler extends Thread {

    private static final System.Logger LOG = System.getLogger(ClientHandler.class.getName());

    static Vector<ClientHandler> clients = new Vector<>();
    private static final ConcurrentMap<Integer, Set<ClientHandler>> USER_CLIENTS =
            new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT_ID = new AtomicInteger(1);

    private final ServerListener listener;
    private final int clientId = NEXT_ID.getAndIncrement();
    private final LocalDateTime connectedAt = LocalDateTime.now();
    private final String address;
    private final RequestRouter router;
    private final FileStorageService storageService;
    private final Object writeLock = new Object();
    final Socket socket;

    private DataInputStream in;
    private DataOutputStream out;
    private volatile Integer registeredUserId;

    public ClientHandler(Socket socket, ServerListener listener) {
        this(
                socket,
                listener,
                FileStorageService.getInstance(),
                new RequestRouter(FileStorageService.getInstance())
        );
    }

    public ClientHandler(Socket socket) {
        this(socket, FileStorageService.getInstance());
    }

    public ClientHandler(Socket socket, FileStorageService storageService) {
        this(socket, null, storageService, new RequestRouter(storageService));
    }

    public ClientHandler(
            Socket socket,
            FileStorageService storageService,
            RequestRouter router) {
        this(socket, null, storageService, router);
    }

    private ClientHandler(
            Socket socket,
            ServerListener listener,
            FileStorageService storageService,
            RequestRouter router) {
        this.socket = socket;
        this.listener = listener;
        this.storageService = storageService;
        this.router = router;
        this.address = socket.getInetAddress().getHostAddress();

        try {
            in = new DataInputStream(new BufferedInputStream(
                    socket.getInputStream(), TcpProtocol.BUFFER_SIZE));
            out = new DataOutputStream(new BufferedOutputStream(
                    socket.getOutputStream(), TcpProtocol.BUFFER_SIZE));
        } catch (IOException ex) {
            System.out.println("Could not open streams: " + ex.getMessage());
            return;
        }

        clients.add(this);
        if (listener != null) {
            listener.onClientConnected(this);
        }
        start();
    }

    public int getClientId() {
        return clientId;
    }

    public String getAddress() {
        return address;
    }

    public LocalDateTime getConnectedAt() {
        return connectedAt;
    }

    public String getUserName() {
        Integer id = router.getSessionUserId();
        return id == null ? "Guest" : "User #" + id;
    }

    public Integer getUserId() {
        return router.getSessionUserId();
    }

    public void disconnect() {
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }

    @Override
    public void run() {
        System.out.println("Client connected: " + socket.getRemoteSocketAddress());
        try {
            while (!socket.isClosed()) {
                TcpProtocol.FrameHeader header;
                try {
                    header = TcpProtocol.readHeader(in);
                } catch (EOFException eof) {
                    break;
                }

                switch (header.getType()) {
                    case TcpProtocol.TYPE_JSON_REQUEST:
                        if (header.getPayloadLength() > 0) {
                            TcpProtocol.drainExact(in, header.getPayloadLength());
                        }
                        sendJsonResponse(handle(header.getMetadataJson()));
                            Integer before = registeredUserId;
                            updateRegistration();
                            if (listener != null && !java.util.Objects.equals(before, registeredUserId)) {
                                listener.onClientUserChanged(this);
}
                        break;

                    case TcpProtocol.TYPE_FILE_UPLOAD:
                        handleFileUpload(header);
                        break;

                    case TcpProtocol.TYPE_FILE_DOWNLOAD:
                        if (header.getPayloadLength() > 0) {
                            TcpProtocol.drainExact(in, header.getPayloadLength());
                        }
                        handleFileDownload(header);
                        break;

                    default:
                        if (header.getPayloadLength() > 0) {
                            TcpProtocol.drainExact(in, header.getPayloadLength());
                        }
                        sendJsonResponse(JsonResponseHandler.error(
                                "Unsupported message type."));
                        break;
                }
            }
        } catch (IOException ex) {
            System.out.println("Client connection error: " + ex.getMessage());
        } finally {
            unregisterUser();
            clients.remove(this);
            if (listener != null) {
                listener.onClientDisconnected(this);
            }
            System.out.println("Client disconnected: " + socket.getRemoteSocketAddress());
            disconnect();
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
            USER_CLIENTS.computeIfAbsent(
                    newUserId, id -> ConcurrentHashMap.newKeySet()).add(this);
        }
    }

    private void unregisterUser() {
        Integer oldUserId = registeredUserId;
        if (oldUserId == null) {
            return;
        }
        registeredUserId = null;

        Set<ClientHandler> connections = USER_CLIENTS.get(oldUserId);
        if (connections != null) {
            connections.remove(this);
            if (connections.isEmpty()) {
                USER_CLIENTS.remove(oldUserId, connections);
            }
        }
    }

    public static void sendEventToUser(int userId, String event) {
        Set<ClientHandler> connections = USER_CLIENTS.get(userId);
        if (connections == null) {
            return;
        }
        for (ClientHandler client : connections) {
            try {
                client.sendJsonResponse(event);
            } catch (IOException ex) {
                client.disconnect();
            }
        }
    }

    private void handleFileUpload(TcpProtocol.FrameHeader header) throws IOException {
        FileStorageService.UploadOutcome outcome = storageService.handleUpload(
                router.getSessionUserId(),
                header.getMetadataJson(),
                header.getPayloadLength(),
                in
        );
        synchronized (writeLock) {
            TcpProtocol.writeFrame(
                    out,
                    TcpProtocol.TYPE_FILE_TRANSFER_RESPONSE,
                    outcome.toMetadataJson()
            );
        }
    }

    private void handleFileDownload(TcpProtocol.FrameHeader header) throws IOException {
        FileStorageService.DownloadOutcome outcome = storageService.prepareDownload(
                router.getSessionUserId(),
                header.getMetadataJson()
        );
        if (!outcome.isSuccess()) {
            LOG.log(System.Logger.Level.WARNING,
                    "File download request failed: {0}", outcome.getMessage());
        }
        synchronized (writeLock) {
            if (!outcome.isSuccess() || outcome.isNotModified()) {
                TcpProtocol.writeFrame(
                        out,
                        TcpProtocol.TYPE_FILE_TRANSFER_RESPONSE,
                        outcome.toMetadataJson()
                );
                return;
            }

            try (InputStream fileIn = new BufferedInputStream(
                    outcome.getStream(), TcpProtocol.BUFFER_SIZE)) {
                LOG.log(System.Logger.Level.INFO,
                        "Streaming file download: clientId={0}, serverPath={1}, bytes={2}, sha256={3}",
                        clientId, outcome.getRelativePath(), outcome.getSize(), outcome.getSha256());
                TcpProtocol.writeFileFrame(
                        out,
                        TcpProtocol.TYPE_FILE_TRANSFER_RESPONSE,
                        outcome.toMetadataJson(),
                        fileIn,
                        outcome.getSize()
                );
            } catch (IOException ex) {
                LOG.log(System.Logger.Level.WARNING,
                        "File download stream failed; connection will be closed to prevent frame desynchronization.", ex);
                throw ex;
            }
        }
    }

    String handle(String line) {
        return router.route(line);
    }

    void sendJsonResponse(String message) throws IOException {
        synchronized (writeLock) {
            TcpProtocol.writeFrame(out, TcpProtocol.TYPE_JSON_RESPONSE, message);
        }
    }

    public static List<ClientHandler> getClients() {
        return new ArrayList<>(clients);
    }
}
