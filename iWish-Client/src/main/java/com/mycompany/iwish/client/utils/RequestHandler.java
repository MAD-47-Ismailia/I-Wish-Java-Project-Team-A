package com.mycompany.iwish.client.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Unified, synchronized TCP protocol handler for both JSON requests and
 * binary file transfers over the single shared Socket connection.
 */
public class RequestHandler implements AutoCloseable {

    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final Gson gson;
    private final Object ioLock = new Object();

    public static final class FileDownloadFrame {
        private final String metadataJson;
        private final long payloadLength;

        public FileDownloadFrame(String metadataJson, long payloadLength) {
            this.metadataJson = metadataJson;
            this.payloadLength = payloadLength;
        }

        public String getMetadataJson() {
            return metadataJson;
        }

        public long getPayloadLength() {
            return payloadLength;
        }
    }

    public RequestHandler(Socket socket) throws IOException {
        this.socket = socket;
        this.in = new DataInputStream(new BufferedInputStream(socket.getInputStream(), TcpProtocol.BUFFER_SIZE));
        this.out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), TcpProtocol.BUFFER_SIZE));

        this.gson = new GsonBuilder()
                .registerTypeAdapter(
                        LocalDateTime.class,
                        new TypeAdapter<LocalDateTime>() {

                    @Override
                    public void write(
                            JsonWriter out,
                            LocalDateTime value
                    ) throws IOException {

                        if (value == null) {
                            out.nullValue();
                        } else {
                            out.value(value.toString());
                        }
                    }

                    @Override
                    public LocalDateTime read(
                            JsonReader in
                    ) throws IOException {

                        if (in.peek() == JsonToken.NULL) {
                            in.nextNull();
                            return null;
                        }

                        return LocalDateTime.parse(
                                in.nextString()
                        );
                    }
                }
                )
                .create();
    }

    // Send a JSON request and receive the server JSON response.
    public String sendRequest(
            String action,
            Object data
    ) throws IOException {
        synchronized (ioLock) {
            ensureConnected();

            Map<String, Object> request = new LinkedHashMap<>();
            request.put("action", action);
            // Gson omits null Map values by default. Always send the protocol's
            // data object, using {} for actions that do not need request fields.
            request.put("data", data == null ? new LinkedHashMap<String, Object>() : data);

            String jsonRequest = gson.toJson(request);
            TcpProtocol.writeFrame(out, TcpProtocol.TYPE_JSON_REQUEST, jsonRequest);

            TcpProtocol.FrameHeader response = TcpProtocol.readHeader(in);
            if (response.getPayloadLength() > 0) {
                TcpProtocol.drainExact(in, response.getPayloadLength());
            }
            if (response.getType() != TcpProtocol.TYPE_JSON_RESPONSE) {
                throw new IOException("Unexpected response frame type: " + response.getType());
            }
            return response.getMetadataJson();
        }
    }

    // Stream a local file upload over the shared TCP connection.
    public String uploadFile(String metadataJson, Path localFile) throws IOException {
        synchronized (ioLock) {
            ensureConnected();
            long fileSize = Files.size(localFile);
            try (InputStream fileIn = new BufferedInputStream(Files.newInputStream(localFile), TcpProtocol.BUFFER_SIZE)) {
                TcpProtocol.writeFileFrame(out, TcpProtocol.TYPE_FILE_UPLOAD, metadataJson, fileIn, fileSize);
            }

            TcpProtocol.FrameHeader response = TcpProtocol.readHeader(in);
            if (response.getPayloadLength() > 0) {
                TcpProtocol.drainExact(in, response.getPayloadLength());
            }
            if (response.getType() != TcpProtocol.TYPE_FILE_TRANSFER_RESPONSE) {
                throw new IOException("Unexpected upload response frame type: " + response.getType());
            }
            return response.getMetadataJson();
        }
    }

    // Request a file download and stream any returned binary payload into targetOut.
    public FileDownloadFrame downloadFile(String metadataJson, OutputStream targetOut) throws IOException {
        synchronized (ioLock) {
            ensureConnected();
            TcpProtocol.writeFrame(out, TcpProtocol.TYPE_FILE_DOWNLOAD, metadataJson);

            TcpProtocol.FrameHeader response = TcpProtocol.readHeader(in);
            if (response.getType() != TcpProtocol.TYPE_FILE_TRANSFER_RESPONSE) {
                if (response.getPayloadLength() > 0) {
                    TcpProtocol.drainExact(in, response.getPayloadLength());
                }
                throw new IOException("Unexpected download response frame type: " + response.getType());
            }

            long payloadLength = response.getPayloadLength();
            if (payloadLength > 0) {
                if (targetOut == null) {
                    TcpProtocol.drainExact(in, payloadLength);
                } else {
                    TcpProtocol.copyExact(in, targetOut, payloadLength);
                }
            }
            return new FileDownloadFrame(response.getMetadataJson(), payloadLength);
        }
    }

    private void ensureConnected() throws IOException {
        if (socket.isClosed() || !socket.isConnected()) {
            throw new IOException("Socket is not connected");
        }
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
