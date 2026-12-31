package com.redisjava;

import com.redisjava.network.TcpServer;

import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        System.out.println("RedisJava server starting...");
        try {
            new TcpServer().run(6380);
        } catch (IOException e) {
            System.err.println("Failed to run server: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
