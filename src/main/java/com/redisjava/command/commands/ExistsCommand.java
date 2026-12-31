package com.redisjava.command.commands;

import com.redisjava.command.Command;
import com.redisjava.command.CommandHandler;
import com.redisjava.protocol.RespError;
import com.redisjava.protocol.RespInteger;
import com.redisjava.protocol.RespValue;
import com.redisjava.store.KeyValueStore;

import java.util.Objects;

public class ExistsCommand implements CommandHandler {
    private final KeyValueStore store;

    public ExistsCommand(KeyValueStore store) {
        this.store = Objects.requireNonNull(store, "store must not be null");
    }

    @Override
    public RespValue handle(Command command) {
        if (command.args().isEmpty()) {
            return new RespError("ERR wrong number of arguments for 'exists' command");
        }
        long count = 0;
        for (String key : command.args()) {
            if (store.exists(key)) {
                count++;
            }
        }
        return new RespInteger(count);
    }
}
