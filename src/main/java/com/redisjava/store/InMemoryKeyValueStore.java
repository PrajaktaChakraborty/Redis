package com.redisjava.store;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class InMemoryKeyValueStore implements KeyValueStore {
    private final Map<String, byte[]> data = new HashMap<>();

    @Override
    public void set(String key, byte[] value) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(value, "value must not be null");
        data.put(key, value);
    }

    @Override
    public Optional<byte[]> get(String key) {
        Objects.requireNonNull(key, "key must not be null");
        return Optional.ofNullable(data.get(key));
    }

    @Override
    public boolean delete(String key) {
        Objects.requireNonNull(key, "key must not be null");
        return data.remove(key) != null;
    }

    @Override
    public boolean exists(String key) {
        Objects.requireNonNull(key, "key must not be null");
        return data.containsKey(key);
    }
}
