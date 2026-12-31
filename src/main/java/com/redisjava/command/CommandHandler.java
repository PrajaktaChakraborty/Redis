package com.redisjava.command;

import com.redisjava.protocol.RespValue;

public interface CommandHandler {
    RespValue handle(Command command);
}
