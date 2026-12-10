/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 *
 * @author engmg
 */
public class RequestHandler implements AutoCloseable {

    private final Socket socket;
    private final BufferedReader reader;
    private final PrintWriter writer;
    private final Gson gson;

    public RequestHandler(Socket socket) throws IOException {
        this.socket = socket;

        this.reader = new BufferedReader(
                new InputStreamReader(
                        socket.getInputStream(),
                        StandardCharsets.UTF_8
                )
        );

        this.writer = new PrintWriter(
                socket.getOutputStream(),
                true,
                StandardCharsets.UTF_8
        );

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

    // Send a request and receive the server response.
    public synchronized String sendRequest(
            String action,
            Object data
    ) throws IOException {

        if (socket.isClosed() || !socket.isConnected()) {
            throw new IOException("Socket is not connected");
        }

        Map<String, Object> request = new LinkedHashMap<>();

        request.put("action", action);
        // Gson omits null Map values by default. Always send the protocol's
        // data object, using {} for actions that do not need request fields.
        request.put("data", data == null ? new LinkedHashMap<String, Object>() : data);

        String jsonRequest = gson.toJson(request);

        writer.println(jsonRequest);

        if (writer.checkError()) {
            throw new IOException("Failed to send request");
        }

        String response = reader.readLine();

        if (response == null) {
            throw new IOException("Server disconnected");
        }

        return response;
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
