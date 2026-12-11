package com.mycompany.iwish.client.utils;

import java.io.IOException;

/**
 * Represents a validated file transfer failure with a user-safe message.
 */
public class FileTransferException extends IOException {

    public FileTransferException(String message) {
        super(message);
    }

    public FileTransferException(String message, Throwable cause) {
        super(message, cause);
    }
}
