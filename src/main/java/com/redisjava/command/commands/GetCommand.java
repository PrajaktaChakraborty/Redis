package com.redisjava.command.commands;

import com.redisjava.command.Command;
import com.redisjava.command.CommandHandler;
import com.redisjava.protocol.RespBulkString;
import com.redisjava.protocol.RespError;
import com.redisjava.protocol.RespValue;
import com.redisjava.store.KeyValueStore;

import java.util.Objects;

public class GetCommand implements CommandHandler {
    private final KeyValueStore store;

    public GetCommand(KeyValueStore store) {
        this.store = Objects.requireNonNull(store, "store must not be null");
    }

    @Override
    public RespValue handle(Command command) {
        if (command.args().size() != 1) {
            return new RespError("ERR wrong number of arguments for 'get' command");
        }
        return store.get(command.args().get(0))
                .map(RespBulkString::new)
                .orElseGet(RespBulkString::nullValue);
    }
}
