package com.redisjava.store;

import java.util.Optional;

public interface KeyValueStore {
    void set(String key, byte[] value);

    Optional<byte[]> get(String key);

    boolean delete(String key);

    boolean exists(String key);
}
