package com.redisjava.command.commands;

import com.redisjava.command.Command;
import com.redisjava.command.CommandHandler;
import com.redisjava.protocol.RespError;
import com.redisjava.protocol.RespSimpleString;
import com.redisjava.protocol.RespValue;
import com.redisjava.store.KeyValueStore;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

public class SetCommand implements CommandHandler {
    private final KeyValueStore store;

    public SetCommand(KeyValueStore store) {
        this.store = Objects.requireNonNull(store, "store must not be null");
    }

    @Override
    public RespValue handle(Command command) {
        if (command.args().size() != 2) {
            return new RespError("ERR wrong number of arguments for 'set' command");
        }
        String key = command.args().get(0);
        byte[] value = command.args().get(1).getBytes(StandardCharsets.UTF_8);
        store.set(key, value);
        return new RespSimpleString("OK");
    }
}
