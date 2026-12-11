package com.mycompany.iwish.client.utils;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Unified binary-safe TCP framing protocol shared across JSON and file transfer messages.
 *
 * Frame layout:
 * [4 bytes: MAGIC]
 * [1 byte : messageType]
 * [4 bytes: metadataLength (UTF-8 bytes)]
 * [8 bytes: payloadLength (raw binary bytes)]
 * [metadataLength bytes: metadata JSON]
 * [payloadLength bytes : binary payload]
 */
public final class TcpProtocol {

    public static final int MAGIC = 0x49575348; // "IWSH"

    public static final byte TYPE_JSON_REQUEST = 1;
    public static final byte TYPE_JSON_RESPONSE = 2;
    public static final byte TYPE_FILE_UPLOAD = 3;
    public static final byte TYPE_FILE_DOWNLOAD = 4;
    public static final byte TYPE_FILE_TRANSFER_RESPONSE = 5;

    public static final int MAX_METADATA_BYTES = 2 * 1024 * 1024; // 2 MB
    public static final long MAX_FRAME_PAYLOAD_BYTES = 512L * 1024 * 1024; // 512 MB
    public static final int BUFFER_SIZE = 64 * 1024; // 64 KB

    private TcpProtocol() {
    }

    public static final class FrameHeader {
        private final byte type;
        private final String metadataJson;
        private final long payloadLength;

        public FrameHeader(byte type, String metadataJson, long payloadLength) {
            this.type = type;
            this.metadataJson = metadataJson;
            this.payloadLength = payloadLength;
        }

        public byte getType() {
            return type;
        }

        public String getMetadataJson() {
            return metadataJson;
        }

        public long getPayloadLength() {
            return payloadLength;
        }
    }

    public static void writeFrame(DataOutputStream out, byte type, String metadataJson) throws IOException {
        byte[] metadataBytes = metadataJson == null
                ? new byte[0]
                : metadataJson.getBytes(StandardCharsets.UTF_8);
        if (metadataBytes.length > MAX_METADATA_BYTES) {
            throw new IOException("Metadata exceeds maximum allowed size.");
        }

        out.writeInt(MAGIC);
        out.writeByte(type);
        out.writeInt(metadataBytes.length);
        out.writeLong(0L);
        if (metadataBytes.length > 0) {
            out.write(metadataBytes);
        }
        out.flush();
    }

    public static void writeFileFrame(
            DataOutputStream out,
            byte type,
            String metadataJson,
            InputStream payloadIn,
            long payloadLength
    ) throws IOException {
        if (payloadLength < 0 || payloadLength > MAX_FRAME_PAYLOAD_BYTES) {
            throw new IOException("Invalid payload length: " + payloadLength);
        }
        byte[] metadataBytes = metadataJson == null
                ? new byte[0]
                : metadataJson.getBytes(StandardCharsets.UTF_8);
        if (metadataBytes.length > MAX_METADATA_BYTES) {
            throw new IOException("Metadata exceeds maximum allowed size.");
        }

        out.writeInt(MAGIC);
        out.writeByte(type);
        out.writeInt(metadataBytes.length);
        out.writeLong(payloadLength);
        if (metadataBytes.length > 0) {
            out.write(metadataBytes);
        }

        if (payloadLength > 0) {
            if (payloadIn == null) {
                throw new IOException("Payload stream is required when payloadLength > 0.");
            }
            byte[] buffer = new byte[BUFFER_SIZE];
            long remaining = payloadLength;
            while (remaining > 0) {
                int toRead = (int) Math.min(buffer.length, remaining);
                int read = payloadIn.read(buffer, 0, toRead);
                if (read == -1) {
                    throw new IOException("Unexpected end of file while streaming payload.");
                }
                out.write(buffer, 0, read);
                remaining -= read;
            }
        }
        out.flush();
    }

    public static FrameHeader readHeader(DataInputStream in) throws IOException {
        int magic;
        try {
            magic = in.readInt();
        } catch (EOFException eof) {
            throw eof;
        }
        if (magic != MAGIC) {
            throw new IOException("Protocol framing error: invalid magic header.");
        }

        byte type = in.readByte();
        int metadataLength = in.readInt();
        long payloadLength = in.readLong();

        if (metadataLength < 0 || metadataLength > MAX_METADATA_BYTES) {
            throw new IOException("Invalid metadata length: " + metadataLength);
        }
        if (payloadLength < 0 || payloadLength > MAX_FRAME_PAYLOAD_BYTES) {
            throw new IOException("Invalid payload length: " + payloadLength);
        }

        String metadataJson = "";
        if (metadataLength > 0) {
            byte[] metadataBytes = new byte[metadataLength];
            in.readFully(metadataBytes);
            metadataJson = new String(metadataBytes, StandardCharsets.UTF_8);
        }

        return new FrameHeader(type, metadataJson, payloadLength);
    }

    public static void copyExact(DataInputStream in, OutputStream out, long length) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        long remaining = length;
        while (remaining > 0) {
            int toRead = (int) Math.min(buffer.length, remaining);
            int read = in.read(buffer, 0, toRead);
            if (read == -1) {
                throw new EOFException("Stream ended before full binary payload was received.");
            }
            out.write(buffer, 0, read);
            remaining -= read;
        }
        out.flush();
    }

    public static void drainExact(DataInputStream in, long length) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        long remaining = length;
        while (remaining > 0) {
            int toRead = (int) Math.min(buffer.length, remaining);
            int read = in.read(buffer, 0, toRead);
            if (read == -1) {
                throw new EOFException("Stream ended while draining payload.");
            }
            remaining -= read;
        }
    }
}
