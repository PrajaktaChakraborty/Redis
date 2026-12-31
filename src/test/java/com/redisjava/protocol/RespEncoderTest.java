package com.redisjava.protocol;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RespEncoderTest {
    private final RespEncoder encoder = new RespEncoder();

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void encodesSimpleString() {
        byte[] actual = encoder.encode(new RespSimpleString("OK"));
        assertArrayEquals(utf8("+OK\r\n"), actual);
    }

    @Test
    void encodesError() {
        byte[] actual = encoder.encode(new RespError("ERR bad"));
        assertArrayEquals(utf8("-ERR bad\r\n"), actual);
    }

    @Test
    void encodesPositiveZeroAndNegativeIntegers() {
        assertArrayEquals(utf8(":42\r\n"), encoder.encode(new RespInteger(42)));
        assertArrayEquals(utf8(":0\r\n"), encoder.encode(new RespInteger(0)));
        assertArrayEquals(utf8(":-7\r\n"), encoder.encode(new RespInteger(-7)));
    }

    @Test
    void encodesAsciiBulkString() {
        byte[] actual = encoder.encode(RespBulkString.of("hi"));
        assertArrayEquals(utf8("$2\r\nhi\r\n"), actual);
    }

    @Test
    void encodesEmptyBulkString() {
        byte[] actual = encoder.encode(RespBulkString.of(""));
        assertArrayEquals(utf8("$0\r\n\r\n"), actual);
    }

    @Test
    void encodesUtf8MultiByteBulkStringUsingByteLength() {
        String text = "café€";
        byte[] payload = utf8(text);
        assertEquals(5, text.length());
        assertEquals(8, payload.length);

        byte[] expected = new byte[4 + payload.length + 2];
        byte[] prefix = utf8("$8\r\n");
        byte[] suffix = utf8("\r\n");
        System.arraycopy(prefix, 0, expected, 0, prefix.length);
        System.arraycopy(payload, 0, expected, prefix.length, payload.length);
        System.arraycopy(suffix, 0, expected, prefix.length + payload.length, suffix.length);

        assertArrayEquals(expected, encoder.encode(RespBulkString.of(text)));
    }

    @Test
    void encodesRawBinaryBulkStringWithoutCorruption() {
        byte[] binary = new byte[]{(byte) 0xFF, 0x00, (byte) 0x80, 0x0D, 0x0A};
        byte[] expected = new byte[]{'$', '5', '\r', '\n', (byte) 0xFF, 0x00, (byte) 0x80, 0x0D, 0x0A, '\r', '\n'};

        assertArrayEquals(expected, encoder.encode(new RespBulkString(binary)));
    }

    @Test
    void encodesNullBulkString() {
        assertArrayEquals(utf8("$-1\r\n"), encoder.encode(RespBulkString.nullValue()));
    }

    @Test
    void encodesMixedTypeArray() {
        RespArray array = new RespArray(List.of(
                RespBulkString.of("SET"),
                new RespInteger(42),
                new RespSimpleString("OK"),
                RespBulkString.nullValue()
        ));
        byte[] expected = utf8("*4\r\n$3\r\nSET\r\n:42\r\n+OK\r\n$-1\r\n");

        assertArrayEquals(expected, encoder.encode(array));
    }

    @Test
    void encodesEmptyArray() {
        assertArrayEquals(utf8("*0\r\n"), encoder.encode(new RespArray(List.of())));
    }

    @Test
    void encodesNullArray() {
        assertArrayEquals(utf8("*-1\r\n"), encoder.encode(new RespArray(null)));
    }

    @Test
    void rejectsCrAndLfInSimpleStringAndError() {
        assertThrows(IllegalArgumentException.class, () -> new RespSimpleString("bad\rvalue"));
        assertThrows(IllegalArgumentException.class, () -> new RespSimpleString("bad\nvalue"));
        assertThrows(IllegalArgumentException.class, () -> new RespError("ERR\rbad"));
        assertThrows(IllegalArgumentException.class, () -> new RespError("ERR\nbad"));
    }
}
