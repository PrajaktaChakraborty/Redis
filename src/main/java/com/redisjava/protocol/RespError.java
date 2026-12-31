package com.redisjava.protocol;

public record RespError(String message) implements RespValue {
    public RespError {
        if (message == null) {
            throw new IllegalArgumentException("Error message must not be null");
        }
        if (message.indexOf('\r') >= 0 || message.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("Error message must not contain CR or LF");
        }
    }
}
