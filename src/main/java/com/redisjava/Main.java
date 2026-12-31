package com.redisjava;

import com.redisjava.command.CommandDispatcher;
import com.redisjava.command.commands.PingCommand;
import com.redisjava.network.TcpServer;

import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        System.out.println("RedisJava server starting...");
        CommandDispatcher dispatcher = new CommandDispatcher();
        dispatcher.register("PING", new PingCommand());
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
