package com.redisjava.protocol;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RespParserTest {
    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static void feedAll(RespParser parser, byte[] bytes) {
        parser.feed(bytes, bytes.length);
    }

    private static void assertBulkString(byte[] expected, RespValue actual) {
        RespBulkString bulk = assertInstanceOf(RespBulkString.class, actual);
        assertArrayEquals(expected, bulk.value());
    }

    @Test
    void parsesSimpleString() {
        RespParser parser = new RespParser();
        feedAll(parser, utf8("+OK\r\n"));

        assertEquals(Optional.of(new RespSimpleString("OK")), parser.tryParseNext());
        assertTrue(parser.tryParseNext().isEmpty());
    }

    @Test
    void parsesError() {
        RespParser parser = new RespParser();
        feedAll(parser, utf8("-ERR bad\r\n"));

        assertEquals(Optional.of(new RespError("ERR bad")), parser.tryParseNext());
        assertTrue(parser.tryParseNext().isEmpty());
    }

    @Test
    void parsesIntegers() {
        RespParser parser = new RespParser();
        feedAll(parser, utf8(":42\r\n:-7\r\n:0\r\n"));

        assertEquals(Optional.of(new RespInteger(42)), parser.tryParseNext());
        assertEquals(Optional.of(new RespInteger(-7)), parser.tryParseNext());
        assertEquals(Optional.of(new RespInteger(0)), parser.tryParseNext());
        assertTrue(parser.tryParseNext().isEmpty());
    }

    @Test
    void parsesBulkStringAndEmptyAndNull() {
        RespParser parser = new RespParser();
        feedAll(parser, utf8("$2\r\nhi\r\n$0\r\n\r\n$-1\r\n"));

        assertBulkString(utf8("hi"), parser.tryParseNext().orElseThrow());
        assertBulkString(new byte[0], parser.tryParseNext().orElseThrow());
        RespBulkString nullBulk = assertInstanceOf(RespBulkString.class, parser.tryParseNext().orElseThrow());
        assertNull(nullBulk.value());
        assertTrue(parser.tryParseNext().isEmpty());
    }

    @Test
    void parsesUtf8MultiByteAndEmbeddedCrLfBulkString() {
        byte[] payload = new byte[]{(byte) 0xE2, (byte) 0x82, (byte) 0xAC, '\r', '\n', 'a'};
        byte[] wire = new byte[4 + payload.length + 2];
        byte[] prefix = utf8("$6\r\n");
        byte[] suffix = utf8("\r\n");
        System.arraycopy(prefix, 0, wire, 0, prefix.length);
        System.arraycopy(payload, 0, wire, prefix.length, payload.length);
        System.arraycopy(suffix, 0, wire, prefix.length + payload.length, suffix.length);

        RespParser parser = new RespParser();
        feedAll(parser, wire);

        assertBulkString(payload, parser.tryParseNext().orElseThrow());
        assertTrue(parser.tryParseNext().isEmpty());
    }

    @Test
    void parsesCommandArray() {
        RespParser parser = new RespParser();
        feedAll(parser, utf8("*3\r\n$3\r\nSET\r\n$3\r\nkey\r\n$3\r\nval\r\n"));

        RespArray array = assertInstanceOf(RespArray.class, parser.tryParseNext().orElseThrow());
        assertEquals(3, array.elements().size());
        assertBulkString(utf8("SET"), array.elements().get(0));
        assertBulkString(utf8("key"), array.elements().get(1));
        assertBulkString(utf8("val"), array.elements().get(2));
        assertTrue(parser.tryParseNext().isEmpty());
    }

    @Test
    void parsesEmptyNullAndNestedArrays() {
        RespParser parser = new RespParser();
        feedAll(parser, utf8("*0\r\n*-1\r\n*2\r\n*1\r\n:9\r\n+OK\r\n"));

        RespArray empty = assertInstanceOf(RespArray.class, parser.tryParseNext().orElseThrow());
        assertEquals(List.of(), empty.elements());

        RespArray nullArray = assertInstanceOf(RespArray.class, parser.tryParseNext().orElseThrow());
        assertNull(nullArray.elements());

        RespArray nested = assertInstanceOf(RespArray.class, parser.tryParseNext().orElseThrow());
        assertEquals(2, nested.elements().size());
        RespArray inner = assertInstanceOf(RespArray.class, nested.elements().get(0));
        assertEquals(List.of(new RespInteger(9)), inner.elements());
        assertEquals(new RespSimpleString("OK"), nested.elements().get(1));
        assertTrue(parser.tryParseNext().isEmpty());
    }

    @Test
    void parsesIncrementallyOneByteAtATime() {
        byte[] command = utf8("*3\r\n$3\r\nSET\r\n$3\r\nkey\r\n$3\r\nval\r\n");
        RespParser parser = new RespParser();
        byte[] single = new byte[1];

        for (int i = 0; i < command.length - 1; i++) {
            single[0] = command[i];
            parser.feed(single, 1);
            assertTrue(parser.tryParseNext().isEmpty(),
                    "Expected incomplete at byte index " + i);
        }

        single[0] = command[command.length - 1];
        parser.feed(single, 1);
        RespArray array = assertInstanceOf(RespArray.class, parser.tryParseNext().orElseThrow());
        assertEquals(3, array.elements().size());
        assertBulkString(utf8("SET"), array.elements().get(0));
        assertBulkString(utf8("key"), array.elements().get(1));
        assertBulkString(utf8("val"), array.elements().get(2));
        assertTrue(parser.tryParseNext().isEmpty());
    }

    @Test
    void parsesPipelinedCommandsInOrder() {
        byte[] pipelined = utf8(
                "*2\r\n$3\r\nGET\r\n$3\r\nfoo\r\n" +
                "*3\r\n$3\r\nSET\r\n$3\r\nbar\r\n$3\r\nbaz\r\n"
        );
        RespParser parser = new RespParser();
        feedAll(parser, pipelined);

        RespArray first = assertInstanceOf(RespArray.class, parser.tryParseNext().orElseThrow());
        assertEquals(2, first.elements().size());
        assertBulkString(utf8("GET"), first.elements().get(0));
        assertBulkString(utf8("foo"), first.elements().get(1));

        RespArray second = assertInstanceOf(RespArray.class, parser.tryParseNext().orElseThrow());
        assertEquals(3, second.elements().size());
        assertBulkString(utf8("SET"), second.elements().get(0));
        assertBulkString(utf8("bar"), second.elements().get(1));
        assertBulkString(utf8("baz"), second.elements().get(2));

        assertTrue(parser.tryParseNext().isEmpty());
    }

    @Test
    void rejectsMalformedTypeByte() {
        RespParser parser = new RespParser();
        feedAll(parser, utf8("Zfoo\r\n"));

        assertThrows(RespProtocolException.class, parser::tryParseNext);
    }

    @Test
    void rejectsBulkStringWithoutTrailingCrLf() {
        RespParser parser = new RespParser();
        feedAll(parser, utf8("$2\r\nhiXX"));

        assertThrows(RespProtocolException.class, parser::tryParseNext);
    }

    @Test
    void rejectsLineNotTerminatedByCrLf() {
        RespParser bareLf = new RespParser();
        feedAll(bareLf, utf8("+OK\n"));
        assertThrows(RespProtocolException.class, bareLf::tryParseNext);

        RespParser bareCr = new RespParser();
        feedAll(bareCr, utf8("+OK\rX"));
        assertThrows(RespProtocolException.class, bareCr::tryParseNext);
    }

    @Test
    void rejectsInvalidLengthsAndIntegers() {
        RespParser badBulkLen = new RespParser();
        feedAll(badBulkLen, utf8("$-2\r\n"));
        assertThrows(RespProtocolException.class, badBulkLen::tryParseNext);

        RespParser badArrayLen = new RespParser();
        feedAll(badArrayLen, utf8("*-2\r\n"));
        assertThrows(RespProtocolException.class, badArrayLen::tryParseNext);

        RespParser badInt = new RespParser();
        feedAll(badInt, utf8(":abc\r\n"));
        assertThrows(RespProtocolException.class, badInt::tryParseNext);
    }
}
