package com.redisjava.command.commands;

import com.redisjava.command.Command;
import com.redisjava.command.CommandHandler;
import com.redisjava.protocol.RespBulkString;
import com.redisjava.protocol.RespError;
import com.redisjava.protocol.RespSimpleString;
import com.redisjava.protocol.RespValue;

public class PingCommand implements CommandHandler {
    @Override
    public RespValue handle(Command command) {
        return switch (command.args().size()) {
            case 0 -> new RespSimpleString("PONG");
            case 1 -> RespBulkString.of(command.args().get(0));
            default -> new RespError("ERR wrong number of arguments for 'ping' command");
        };
    }
}
