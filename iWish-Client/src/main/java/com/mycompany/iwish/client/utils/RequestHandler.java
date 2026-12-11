
package com.mycompany.iwish.client.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;

public class RequestHandler implements AutoCloseable {

    private static final String DISCONNECTED = "__SOCKET_DISCONNECTED__";

    private final Socket socket;
    private final BufferedReader reader;
    private final PrintWriter writer;
    private final Gson gson;

    private final BlockingQueue<String> responses = new LinkedBlockingQueue<>();

    private volatile Consumer<String> eventListener;
    private volatile boolean closed;

    public RequestHandler(Socket socket) throws IOException {

        this.socket = socket;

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

        gson = new GsonBuilder()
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

                                return LocalDateTime.parse(in.nextString());
                            }
                        }
                )
                .create();

        // Only this thread reads from the socket.
        Thread readerThread = new Thread(
                this::readLoop,
                "socket-reader"
        );

        readerThread.setDaemon(true);
        readerThread.start();
    }

    private void readLoop() {

        try {

            String line;

            while ((line = reader.readLine()) != null) {

                if (isEvent(line)) {

                    Consumer<String> listener = eventListener;

                    if (listener != null) {
                        try {
                            listener.accept(line);
                        } catch (RuntimeException ex) {
                            ex.printStackTrace();
                        }
                    }

                } else {

                    // Normal request response.
                    responses.put(line);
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
        this.eventListener = listener;
    }

    // Send a request and wait for its response.
    public synchronized String sendRequest(
            String action,
            Object data
    ) throws IOException {

        if (closed || socket.isClosed() || !socket.isConnected()) {
            throw new IOException("Socket is not connected");
        }

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("action", action);
        request.put("data", data);

        writer.println(gson.toJson(request));

        if (writer.checkError()) {
            throw new IOException("Failed to send request");
        }

        try {

            String response = responses.take();

            if (DISCONNECTED.equals(response)) {
                throw new IOException("Server disconnected");
            }

            return response;

        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();
            throw new IOException("Request interrupted", ex);
        }
    }

    @Override
    public void close() throws IOException {

        closed = true;
        responses.offer(DISCONNECTED);
        socket.close();
    }
}
