package com.redisjava.protocol;

public record RespSimpleString(String value) implements RespValue {
    public RespSimpleString {
        if (value == null) {
            throw new IllegalArgumentException("Simple string value must not be null");
        }
        if (value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("Simple string must not contain CR or LF");
        }
    }
}
