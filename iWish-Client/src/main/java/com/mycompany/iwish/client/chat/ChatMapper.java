/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.chat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.TypeAdapter;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author ok
 */
public class ChatMapper {
        /* The server said no, or the answer is not what we expect. getMessage() is safe to show to the user. */
    public static class ResponseException extends RuntimeException {
        public ResponseException(String message) {
            super(message);
        }
    }

    private static final String UNEXPECTED = "Unexpected response from the server";

    // reads LocalDateTime from text, e.g. "2026-12-09T12:30", the way the server writes it
    private static final Gson GSON = new GsonBuilder()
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

    private static final Type CONVERSATIONS = new TypeToken<List<ConversationSummary>>() { }.getType();
    private static final Type MESSAGES = new TypeToken<List<ChatMessage>>() { }.getType();

    private ChatMapper() { }

    /* GET_CONVERSATIONS -> the sidebar list (empty if the user has no chats). */
    public static List<ConversationSummary> toConversations(String response) {
        return readList(dataOf(response), CONVERSATIONS);
    }

    /* ENSURE_SECRET_GIFT_CONVERSATION -> the group selected after initialization. */
    public static ConversationSummary toConversation(String response) {
        return readObject(dataOf(response), ConversationSummary.class);
    }

    /* GET_MESSAGES -> the messages of one chat, oldest first. */
    public static List<ChatMessage> toMessages(String response) {
        return readList(dataOf(response), MESSAGES);
    }

    /* GET_GIFT_INFO -> the gift card data. */
    public static GiftInfo toGiftInfo(String response) {
        return readObject(dataOf(response), GiftInfo.class);
    }

    /* SEND_MESSAGE -> the saved message (with its id and the server's time). */
    public static ChatMessage toMessage(String response) {
        return readObject(dataOf(response), ChatMessage.class);
    }

    // ------------------------------------------------------------ helpers

    /* Checks "success" and returns the "data" part (null if there is none). */
    private static JsonElement dataOf(String response) {
        JsonObject answer;
        try {
            answer = JsonParser.parseString(response).getAsJsonObject();
        } catch (RuntimeException e) {   // not JSON, or null
            throw new ResponseException(UNEXPECTED);
        }

        JsonElement success = answer.get("success");
        boolean ok = success != null && success.isJsonPrimitive() && success.getAsBoolean();
        if (!ok) {
            JsonElement message = answer.get("message");
            throw new ResponseException(message != null && message.isJsonPrimitive()
                    ? message.getAsString() : UNEXPECTED);
        }
        return answer.get("data");
    }

    private static <T> List<T> readList(JsonElement data, Type listType) {
        if (data == null || data.isJsonNull()) {
            return new ArrayList<>();
        }
        try {
            List<T> list = GSON.fromJson(data, listType);
            return list == null ? new ArrayList<T>() : list;
        } catch (JsonParseException e) {
            throw new ResponseException(UNEXPECTED);
        }
    }

    private static <T> T readObject(JsonElement data, Class<T> type) {
        if (data == null || data.isJsonNull()) {
            throw new ResponseException(UNEXPECTED);
        }
        try {
            return GSON.fromJson(data, type);
        } catch (JsonParseException e) {
            throw new ResponseException(UNEXPECTED);
        }
    }
    
    
    
    
    public static ChatMessage toEventMessage(String eventJson) {

    try {

        JsonObject root = JsonParser.parseString(eventJson).getAsJsonObject();

        if (!root.has("event")
                || !"NEW_MESSAGE".equals(root.get("event").getAsString())) {
            throw new ResponseException(UNEXPECTED);
        }

        return readObject(root.get("data"), ChatMessage.class);

    } catch (ResponseException ex) {

        throw ex;

    } catch (RuntimeException ex) {

        throw new ResponseException(UNEXPECTED);
    }
}
    
    
    public static boolean isNewMessageEvent(String eventJson) {
    try {
        JsonObject root = JsonParser.parseString(eventJson).getAsJsonObject();
        return root.has("event") && "NEW_MESSAGE".equals(root.get("event").getAsString());
    } catch (RuntimeException ex) {
        return false;
    }
}
    
    
    
    
}
