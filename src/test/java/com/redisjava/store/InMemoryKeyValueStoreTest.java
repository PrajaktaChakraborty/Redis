package com.redisjava.store;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryKeyValueStoreTest {
    @Test
    void setThenGetReturnsStoredValue() {
        KeyValueStore store = new InMemoryKeyValueStore();
        byte[] value = "bar".getBytes(StandardCharsets.UTF_8);

        store.set("foo", value);

        Optional<byte[]> result = store.get("foo");
        assertTrue(result.isPresent());
        assertArrayEquals(value, result.get());
    }

    @Test
    void setOverwritesExistingValueAndPreservesBinaryBytes() {
        KeyValueStore store = new InMemoryKeyValueStore();
        store.set("bin", new byte[]{1, 2, 3});
        byte[] updated = new byte[]{(byte) 0xFF, 0x00, (byte) 0x80};

        store.set("bin", updated);

        assertArrayEquals(updated, store.get("bin").orElseThrow());
    }

    @Test
    void getMissingKeyReturnsEmpty() {
        KeyValueStore store = new InMemoryKeyValueStore();

        assertTrue(store.get("missing").isEmpty());
    }

    @Test
    void deleteRemovesExistingKeyAndReportsExistence() {
        KeyValueStore store = new InMemoryKeyValueStore();
        store.set("k", "v".getBytes(StandardCharsets.UTF_8));

        assertTrue(store.delete("k"));
        assertTrue(store.get("k").isEmpty());
        assertFalse(store.delete("k"));
        assertFalse(store.delete("never-set"));
    }

    @Test
    void existsReflectsSetAndDeleteState() {
        KeyValueStore store = new InMemoryKeyValueStore();

        assertFalse(store.exists("a"));
        store.set("a", "1".getBytes(StandardCharsets.UTF_8));
        assertTrue(store.exists("a"));
        store.delete("a");
        assertFalse(store.exists("a"));
    }
}
