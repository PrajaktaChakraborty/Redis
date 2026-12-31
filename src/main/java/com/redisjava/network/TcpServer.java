package com.redisjava.network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class TcpServer {
    public void runOnce(int port) throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port);
             Socket clientSocket = serverSocket.accept()) {
            System.out.println("Client connected: " + clientSocket.getRemoteSocketAddress());
        }
    }
}
