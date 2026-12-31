package com.redisjava.protocol;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class RespParser {
    private static final int INITIAL_CAPACITY = 1024;

    private byte[] buffer = new byte[INITIAL_CAPACITY];
    private int readPos = 0;
    private int writePos = 0;

    public void feed(byte[] data, int length) {
        if (data == null) {
            throw new IllegalArgumentException("data must not be null");
        }
        if (length < 0 || length > data.length) {
            throw new IllegalArgumentException("Invalid length: " + length);
        }
        if (length == 0) {
            return;
        }
        ensureCapacity(length);
        System.arraycopy(data, 0, buffer, writePos, length);
        writePos += length;
    }

    public Optional<RespValue> tryParseNext() {
        if (readPos == writePos) {
            return Optional.empty();
        }
        Cursor cursor = new Cursor(readPos);
        RespValue value = parseValue(cursor);
        if (value == null) {
            return Optional.empty();
        }
        readPos = cursor.pos;
        if (readPos == writePos) {
            readPos = 0;
            writePos = 0;
        }
        return Optional.of(value);
    }

    private void ensureCapacity(int incomingLength) {
        if (buffer.length - writePos >= incomingLength) {
            return;
        }
        int unread = writePos - readPos;
        if (readPos > 0) {
            System.arraycopy(buffer, readPos, buffer, 0, unread);
            readPos = 0;
            writePos = unread;
        }
        if (buffer.length - writePos < incomingLength) {
            int required = writePos + incomingLength;
            int newCapacity = Math.max(buffer.length * 2, required);
            buffer = Arrays.copyOf(buffer, newCapacity);
        }
    }

    private RespValue parseValue(Cursor cursor) {
        if (cursor.pos >= writePos) {
            return null;
        }
        byte prefix = buffer[cursor.pos++];
        return switch (prefix) {
            case '+' -> {
                String line = readLine(cursor, StandardCharsets.UTF_8);
                yield line == null ? null : new RespSimpleString(line);
            }
            case '-' -> {
                String line = readLine(cursor, StandardCharsets.UTF_8);
                yield line == null ? null : new RespError(line);
            }
            case ':' -> {
                String line = readLine(cursor, StandardCharsets.US_ASCII);
                yield line == null ? null : new RespInteger(parseInteger(line));
            }
            case '$' -> parseBulkString(cursor);
            case '*' -> parseArray(cursor);
            default -> throw new RespProtocolException(
                    "Invalid RESP type byte: 0x" + String.format("%02X", prefix));
        };
    }

    private RespValue parseBulkString(Cursor cursor) {
        String line = readLine(cursor, StandardCharsets.US_ASCII);
        if (line == null) {
            return null;
        }
        long length = parseLength(line, "bulk string");
        if (length == -1) {
            return RespBulkString.nullValue();
        }
        if (length < -1 || length > Integer.MAX_VALUE - 2) {
            throw new RespProtocolException("Invalid bulk string length: " + length);
        }
        int byteLength = (int) length;
        long available = (long) writePos - cursor.pos;
        if (available < (long) byteLength + 2L) {
            return null;
        }
        int payloadEnd = cursor.pos + byteLength;
        if (buffer[payloadEnd] != '\r' || buffer[payloadEnd + 1] != '\n') {
            throw new RespProtocolException("Bulk string payload not terminated by CRLF");
        }
        byte[] payload = Arrays.copyOfRange(buffer, cursor.pos, payloadEnd);
        cursor.pos = payloadEnd + 2;
        return new RespBulkString(payload);
    }

    private RespValue parseArray(Cursor cursor) {
        String line = readLine(cursor, StandardCharsets.US_ASCII);
        if (line == null) {
            return null;
        }
        long count = parseLength(line, "array");
        if (count == -1) {
            return new RespArray(null);
        }
        if (count < -1 || count > Integer.MAX_VALUE) {
            throw new RespProtocolException("Invalid array length: " + count);
        }
        List<RespValue> elements = new ArrayList<>((int) Math.min(count, 16));
        for (long i = 0; i < count; i++) {
            RespValue element = parseValue(cursor);
            if (element == null) {
                return null;
            }
            elements.add(element);
        }
        return new RespArray(elements);
    }

    private String readLine(Cursor cursor, Charset charset) {
        int start = cursor.pos;
        for (int i = start; i < writePos; i++) {
            byte b = buffer[i];
            if (b == '\r') {
                if (i + 1 >= writePos) {
                    return null;
                }
                if (buffer[i + 1] != '\n') {
                    throw new RespProtocolException("Expected LF after CR");
                }
                String line = new String(buffer, start, i - start, charset);
                cursor.pos = i + 2;
                return line;
            }
            if (b == '\n') {
                throw new RespProtocolException("Line terminator LF without preceding CR");
            }
        }
        return null;
    }

    private static long parseInteger(String line) {
        try {
            return Long.parseLong(line);
        } catch (NumberFormatException e) {
            throw new RespProtocolException("Invalid RESP integer: " + line, e);
        }
    }

    private static long parseLength(String line, String type) {
        if (line.equals("-1")) {
            return -1;
        }
        if (line.isEmpty()) {
            throw new RespProtocolException("Empty " + type + " length");
        }
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c < '0' || c > '9') {
                throw new RespProtocolException("Invalid " + type + " length: " + line);
            }
        }
        try {
            return Long.parseLong(line);
        } catch (NumberFormatException e) {
            throw new RespProtocolException("Invalid " + type + " length: " + line, e);
        }
    }

    private static final class Cursor {
        int pos;

        Cursor(int pos) {
            this.pos = pos;
        }
    }
}
