package com.redisjava.command.commands;

import com.redisjava.command.Command;
import com.redisjava.command.CommandHandler;
import com.redisjava.protocol.RespBulkString;
import com.redisjava.protocol.RespError;
import com.redisjava.protocol.RespValue;

public class EchoCommand implements CommandHandler {
    @Override
    public RespValue handle(Command command) {
        if (command.args().size() != 1) {
            return new RespError("ERR wrong number of arguments for 'echo' command");
        }
        return RespBulkString.of(command.args().get(0));
    }
}
