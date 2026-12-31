package com.redisjava.network;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class TcpServer {
    public void run(int port) throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            byte[] buffer = new byte[1024];
            while (true) {
                try (Socket clientSocket = serverSocket.accept()) {
                    String clientAddress = String.valueOf(clientSocket.getRemoteSocketAddress());
                    System.out.println("Client connected: " + clientAddress);
                    try {
                        InputStream in = clientSocket.getInputStream();
                        OutputStream out = clientSocket.getOutputStream();
                        int bytesRead;
                        while ((bytesRead = in.read(buffer)) != -1) {
                            out.write(buffer, 0, bytesRead);
                            out.flush();
                        }
                    } catch (IOException e) {
                        // Client disconnected abruptly or I/O failed; continue serving next client.
                    } finally {
                        System.out.println("Client disconnected: " + clientAddress);
                    }
                }
            }
        }
    }
}
