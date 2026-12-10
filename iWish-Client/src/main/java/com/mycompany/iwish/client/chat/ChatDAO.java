/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.client.chat;

import com.mycompany.iwish.client.utils.RequestHandler;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 *
 * @author ok
 */
public class ChatDAO {
    public static final String GET_CONVERSATIONS = "GET_CONVERSATIONS";
    public static final String GET_MESSAGES = "GET_MESSAGES";
    public static final String GET_GIFT_INFO = "GET_GIFT_INFO";
    public static final String SEND_MESSAGE = "SEND_MESSAGE";

    private final RequestHandler requests;

    public ChatDAO(RequestHandler requests) {
        this.requests = requests;
    }

    /* Sidebar. secret = false -> Friends tab, true -> Secret gifts tab. */
    public String getConversations(boolean secret) throws IOException {
        return requests.sendRequest(GET_CONVERSATIONS, data("secret", secret));
    }

    /* Opening a chat: all its messages. */
    public String getMessages(int conversationId) throws IOException {
        return requests.sendRequest(GET_MESSAGES, data("conversationId", conversationId));
    }

    /* Opening a gift group: data for the gift card and the "hidden from" notice. */
    public String getGiftInfo(int conversationId) throws IOException {
        return requests.sendRequest(GET_GIFT_INFO, data("conversationId", conversationId));
    }

    public String sendMessage(int conversationId, String content) throws IOException {
        return requests.sendRequest(SEND_MESSAGE,
                data("conversationId", conversationId, "content", content));
    }

    /* data("conversationId", 1, "content", "hi") -> {conversationId=1, content=hi} */
    private static Map<String, Object> data(Object... keysAndValues) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            m.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return m;
    }
}
