package com.mycompany.iwish.client.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;

public class RequestHandler implements AutoCloseable {

    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final Gson gson;
    private final BlockingQueue<ResponseFrame> responses = new LinkedBlockingQueue<>();

    private volatile Consumer<String> eventListener;
    private volatile OutputStream downloadOutput;
    private volatile boolean closed;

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

    private static final class ResponseFrame {
        private final byte type;
        private final String metadataJson;
        private final long payloadLength;
        private final boolean disconnected;

        private ResponseFrame(
                byte type,
                String metadataJson,
                long payloadLength,
                boolean disconnected) {
            this.type = type;
            this.metadataJson = metadataJson;
            this.payloadLength = payloadLength;
            this.disconnected = disconnected;
        }
    }

    private static final ResponseFrame DISCONNECTED =
            new ResponseFrame((byte) 0, null, 0, true);

    public RequestHandler(Socket socket) throws IOException {
        this.socket = socket;
        in = new DataInputStream(new BufferedInputStream(
                socket.getInputStream(), TcpProtocol.BUFFER_SIZE));
        out = new DataOutputStream(new BufferedOutputStream(
                socket.getOutputStream(), TcpProtocol.BUFFER_SIZE));
        gson = new GsonBuilder()
                .registerTypeAdapter(LocalDateTime.class, new TypeAdapter<LocalDateTime>() {
                    @Override
                    public void write(JsonWriter out, LocalDateTime value) throws IOException {
                        if (value == null) {
                            out.nullValue();
                        } else {
                            out.value(value.toString());
                        }
                    }

                    @Override
                    public LocalDateTime read(JsonReader in) throws IOException {
                        if (in.peek() == JsonToken.NULL) {
                            in.nextNull();
                            return null;
                        }
                        return LocalDateTime.parse(in.nextString());
                    }
                })
                .create();

        Thread readerThread = new Thread(this::readLoop, "socket-reader");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    private void readLoop() {
        try {
            while (!closed) {
                TcpProtocol.FrameHeader frame = TcpProtocol.readHeader(in);
                if (frame.getType() == TcpProtocol.TYPE_JSON_RESPONSE) {
                    if (frame.getPayloadLength() > 0) {
                        TcpProtocol.drainExact(in, frame.getPayloadLength());
                    }
                    if (isEvent(frame.getMetadataJson())) {
                        Consumer<String> listener = eventListener;
                        if (listener != null) {
                            try {
                                listener.accept(frame.getMetadataJson());
                            } catch (RuntimeException ex) {
                                ex.printStackTrace();
                            }
                        }
                    } else {
                        responses.put(new ResponseFrame(
                                frame.getType(),
                                frame.getMetadataJson(),
                                frame.getPayloadLength(),
                                false
                        ));
                    }
                } else if (frame.getType() == TcpProtocol.TYPE_FILE_TRANSFER_RESPONSE) {
                    OutputStream target = downloadOutput;
                    if (frame.getPayloadLength() > 0) {
                        if (target == null) {
                            TcpProtocol.drainExact(in, frame.getPayloadLength());
                        } else {
                            TcpProtocol.copyExact(in, target, frame.getPayloadLength());
                        }
                    }
                    responses.put(new ResponseFrame(
                            frame.getType(),
                            frame.getMetadataJson(),
                            frame.getPayloadLength(),
                            false
                    ));
                } else if (frame.getPayloadLength() > 0) {
                    TcpProtocol.drainExact(in, frame.getPayloadLength());
                }
            }
        } catch (IOException ex) {
            if (!closed) {
                System.err.println("Socket reader stopped: " + ex.getMessage());
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } finally {
            closed = true;
            responses.offer(DISCONNECTED);
        }
    }

    private boolean isEvent(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            return root.has("event");
        } catch (RuntimeException ex) {
            return false;
        }
    }

    public void setEventListener(Consumer<String> listener) {
        eventListener = listener;
    }

    public synchronized String sendRequest(String action, Object data) throws IOException {
        ensureConnected();

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("action", action);
        request.put("data", data == null ? new LinkedHashMap<String, Object>() : data);
        TcpProtocol.writeFrame(out, TcpProtocol.TYPE_JSON_REQUEST, gson.toJson(request));

        ResponseFrame response = awaitResponse();
        if (response.type != TcpProtocol.TYPE_JSON_RESPONSE) {
            throw new IOException("Unexpected response frame type: " + response.type);
        }
        return response.metadataJson;
    }

    public synchronized String uploadFile(String metadataJson, Path localFile)
            throws IOException {
        ensureConnected();
        long fileSize = Files.size(localFile);
        try (InputStream fileIn = new BufferedInputStream(
                Files.newInputStream(localFile), TcpProtocol.BUFFER_SIZE)) {
            TcpProtocol.writeFileFrame(
                    out, TcpProtocol.TYPE_FILE_UPLOAD, metadataJson, fileIn, fileSize);
        }

        ResponseFrame response = awaitResponse();
        if (response.type != TcpProtocol.TYPE_FILE_TRANSFER_RESPONSE) {
            throw new IOException("Unexpected upload response frame type: " + response.type);
        }
        return response.metadataJson;
    }

    public synchronized FileDownloadFrame downloadFile(
            String metadataJson,
            OutputStream targetOut) throws IOException {
        ensureConnected();
        downloadOutput = targetOut;
        try {
            TcpProtocol.writeFrame(out, TcpProtocol.TYPE_FILE_DOWNLOAD, metadataJson);
            ResponseFrame response = awaitResponse();
            if (response.type != TcpProtocol.TYPE_FILE_TRANSFER_RESPONSE) {
                throw new IOException("Unexpected download response frame type: " + response.type);
            }
            return new FileDownloadFrame(response.metadataJson, response.payloadLength);
        } finally {
            downloadOutput = null;
        }
    }

    private ResponseFrame awaitResponse() throws IOException {
        try {
            ResponseFrame response = responses.take();
            if (response.disconnected) {
                throw new IOException("Server disconnected");
            }
            return response;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", ex);
        }
    }

    private void ensureConnected() throws IOException {
        if (closed || socket.isClosed() || !socket.isConnected()) {
            throw new IOException("Socket is not connected");
        }
    }

    /** False once the server has dropped the connection or close() was called. */
    public boolean isAlive() {
        return !closed && !socket.isClosed();
    }

    @Override
    public void close() throws IOException {
        closed = true;
        responses.offer(DISCONNECTED);
        socket.close();
    }
}