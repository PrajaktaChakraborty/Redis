package com.redisjava.command;

import com.redisjava.protocol.RespError;
import com.redisjava.protocol.RespValue;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class CommandDispatcher {
    private final Map<String, CommandHandler> handlers = new HashMap<>();

    public void register(String name, CommandHandler handler) {
        Objects.requireNonNull(name, "command name must not be null");
        Objects.requireNonNull(handler, "command handler must not be null");
        handlers.put(name.toUpperCase(Locale.ROOT), handler);
    }

    public RespValue dispatch(Command command) {
        Objects.requireNonNull(command, "command must not be null");
        CommandHandler handler = handlers.get(command.name().toUpperCase(Locale.ROOT));
        if (handler == null) {
            String safeName = command.name().replace('\r', ' ').replace('\n', ' ');
            return new RespError("ERR unknown command '" + safeName + "'");
        }
        return handler.handle(command);
    }
}
