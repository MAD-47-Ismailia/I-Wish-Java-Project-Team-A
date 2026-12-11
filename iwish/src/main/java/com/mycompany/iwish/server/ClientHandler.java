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
import java.nio.file.Files;
import java.util.Vector;

public class ClientHandler extends Thread {

    // every connected client (will be used later to push messages to other users)
    static Vector<ClientHandler> clients = new Vector<ClientHandler>();

    // routes each request line to the right feature handler
    private final RequestRouter router;
    private final FileStorageService storageService;
    private final Object writeLock = new Object();

    final Socket socket;
    private DataInputStream in;
    private DataOutputStream out;

    public ClientHandler(Socket socket) {
        this(socket, FileStorageService.getInstance());
    }

    public ClientHandler(Socket socket, FileStorageService storageService) {
        this(socket, storageService, new RequestRouter(storageService));
    }

    public ClientHandler(Socket socket, FileStorageService storageService, RequestRouter router) {
        this.socket = socket;
        this.storageService = storageService;
        this.router = router;
        try {
            this.in = new DataInputStream(new BufferedInputStream(socket.getInputStream(), TcpProtocol.BUFFER_SIZE));
            this.out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), TcpProtocol.BUFFER_SIZE));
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
                        String response = handle(header.getMetadataJson());
                        sendJsonResponse(response);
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
                        sendJsonResponse(JsonResponseHandler.error("Unsupported message type."));
                        break;
                }
            }
        } catch (IOException ex) {
            // Connection closed or protocol/stream interrupted
        } finally {
            clients.remove(this);
            System.out.println("Client disconnected: " + socket.getRemoteSocketAddress());
            try {
                socket.close();
            } catch (IOException ignored) {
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
            TcpProtocol.writeFrame(out, TcpProtocol.TYPE_FILE_TRANSFER_RESPONSE, outcome.toMetadataJson());
        }
    }

    private void handleFileDownload(TcpProtocol.FrameHeader header) throws IOException {
        FileStorageService.DownloadOutcome outcome = storageService.prepareDownload(
                router.getSessionUserId(),
                header.getMetadataJson()
        );
        synchronized (writeLock) {
            if (!outcome.isSuccess() || outcome.isNotModified()) {
                TcpProtocol.writeFrame(out, TcpProtocol.TYPE_FILE_TRANSFER_RESPONSE, outcome.toMetadataJson());
                return;
            }
            try (InputStream fileIn = new BufferedInputStream(Files.newInputStream(outcome.getFilePath()), TcpProtocol.BUFFER_SIZE)) {
                TcpProtocol.writeFileFrame(
                        out,
                        TcpProtocol.TYPE_FILE_TRANSFER_RESPONSE,
                        outcome.toMetadataJson(),
                        fileIn,
                        outcome.getSize()
                );
            }
        }
    }

    /**
     * Takes one request JSON payload and returns one response JSON payload.
     */
    String handle(String line) {
        return router.route(line);
    }

    /* Synchronized so two threads never interleave frames on the same socket. */
    void sendJsonResponse(String message) throws IOException {
        synchronized (writeLock) {
            TcpProtocol.writeFrame(out, TcpProtocol.TYPE_JSON_RESPONSE, message);
        }
    }
}
