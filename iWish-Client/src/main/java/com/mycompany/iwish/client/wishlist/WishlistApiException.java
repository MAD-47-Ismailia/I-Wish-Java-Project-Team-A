package com.mycompany.iwish.client.wishlist;

import java.io.IOException;

/**
 * A request the server understood but could not complete.
 */
public final class WishlistApiException extends IOException {

    private final String serverMessage;

    public WishlistApiException(String serverMessage) {
        super(serverMessage);
        this.serverMessage = serverMessage;
    }

    public String getUserMessage() {
        return getUserMessage("wishlist");
    }

    public String getUserMessage(String feature) {
        String message = serverMessage == null ? "" : serverMessage.trim();
        String lower = message.toLowerCase(java.util.Locale.ROOT);
        if (message.isEmpty() || lower.contains("invalid request format")
                || lower.startsWith("failed to") || lower.contains("internal server")
                || lower.contains("something went wrong") || lower.contains("sql")
                || lower.startsWith("unknown action") || lower.startsWith("missing field")
                || lower.startsWith("request data must") || lower.endsWith("must be a number.")) {
            return "The server could not complete the " + feature + " request. Please try again.";
        }
        return message;
    }
}
