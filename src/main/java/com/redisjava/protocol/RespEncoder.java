package com.redisjava.protocol;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class RespEncoder {
    private static final byte[] CRLF = new byte[]{'\r', '\n'};
    private static final byte[] NULL_BULK_STRING = "$-1\r\n".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] NULL_ARRAY = "*-1\r\n".getBytes(StandardCharsets.US_ASCII);

    public byte[] encode(RespValue value) {
        if (value == null) {
            throw new IllegalArgumentException("RespValue must not be null");
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        encodeInto(value, out);
        return out.toByteArray();
    }

    private void encodeInto(RespValue value, ByteArrayOutputStream out) {
        switch (value) {
            case RespSimpleString(String s) -> {
                out.write('+');
                out.writeBytes(s.getBytes(StandardCharsets.UTF_8));
                out.writeBytes(CRLF);
            }
            case RespError(String message) -> {
                out.write('-');
                out.writeBytes(message.getBytes(StandardCharsets.UTF_8));
                out.writeBytes(CRLF);
            }
            case RespInteger(long n) -> {
                out.write(':');
                out.writeBytes(Long.toString(n).getBytes(StandardCharsets.US_ASCII));
                out.writeBytes(CRLF);
            }
            case RespBulkString(byte[] bytes) -> {
                if (bytes == null) {
                    out.writeBytes(NULL_BULK_STRING);
                } else {
                    out.write('$');
                    out.writeBytes(Integer.toString(bytes.length).getBytes(StandardCharsets.US_ASCII));
                    out.writeBytes(CRLF);
                    out.writeBytes(bytes);
                    out.writeBytes(CRLF);
                }
            }
            case RespArray(List<RespValue> elements) -> {
                if (elements == null) {
                    out.writeBytes(NULL_ARRAY);
                } else {
                    out.write('*');
                    out.writeBytes(Integer.toString(elements.size()).getBytes(StandardCharsets.US_ASCII));
                    out.writeBytes(CRLF);
                    for (RespValue element : elements) {
                        encodeInto(element, out);
                    }
                }
            }
        }
    }
}
