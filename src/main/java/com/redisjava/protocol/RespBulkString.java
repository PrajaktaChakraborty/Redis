package com.redisjava.protocol;

import java.nio.charset.StandardCharsets;

public record RespBulkString(byte[] value) implements RespValue {
    public static RespBulkString of(String s) {
        if (s == null) {
            throw new IllegalArgumentException("String must not be null; use nullValue() instead");
        }
        return new RespBulkString(s.getBytes(StandardCharsets.UTF_8));
    }

    public static RespBulkString nullValue() {
        return new RespBulkString(null);
    }
}
