package com.redisjava;

import com.redisjava.command.CommandDispatcher;
import com.redisjava.command.commands.DelCommand;
import com.redisjava.command.commands.EchoCommand;
import com.redisjava.command.commands.ExistsCommand;
import com.redisjava.command.commands.GetCommand;
import com.redisjava.command.commands.PingCommand;
import com.redisjava.command.commands.SetCommand;
import com.redisjava.network.TcpServer;
import com.redisjava.store.InMemoryKeyValueStore;
import com.redisjava.store.KeyValueStore;

import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        System.out.println("RedisJava server starting...");
        KeyValueStore store = new InMemoryKeyValueStore();
        CommandDispatcher dispatcher = new CommandDispatcher();
        dispatcher.register("PING", new PingCommand());
        dispatcher.register("ECHO", new EchoCommand());
        dispatcher.register("SET", new SetCommand(store));
        dispatcher.register("GET", new GetCommand(store));
        dispatcher.register("DEL", new DelCommand(store));
        dispatcher.register("EXISTS", new ExistsCommand(store));
        TcpServer server = new TcpServer(dispatcher);
        try {
            server.run(6380);
        } catch (IOException e) {
            System.err.println("Failed to run server: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
