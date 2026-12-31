package com.redisjava.network;

import com.redisjava.command.CommandDispatcher;
import com.redisjava.command.commands.PingCommand;
import com.redisjava.protocol.RespArray;
import com.redisjava.protocol.RespBulkString;
import com.redisjava.protocol.RespEncoder;
import com.redisjava.protocol.RespError;
import com.redisjava.protocol.RespSimpleString;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class TcpServerPingTest {
    private final RespEncoder encoder = new RespEncoder();
    private ServerSocket serverSocket;
    private Thread serverThread;
    private int port;

    @BeforeEach
    void setUp() throws IOException {
        CommandDispatcher dispatcher = new CommandDispatcher();
        dispatcher.register("PING", new PingCommand());
        TcpServer server = new TcpServer(dispatcher);

        serverSocket = new ServerSocket(0);
        port = serverSocket.getLocalPort();
        serverThread = new Thread(() -> {
            try {
                server.run(serverSocket);
            } catch (IOException e) {
                if (!serverSocket.isClosed()) {
                    throw new RuntimeException(e);
                }
            }
        }, "tcp-server-ping-test");
        serverThread.start();
    }

    @AfterEach
    void tearDown() throws IOException, InterruptedException {
        serverSocket.close();
        serverThread.join(2000);
        assertFalse(serverThread.isAlive(), "Server thread did not shut down cleanly");
    }

    @Test
    void pingWithoutArgsReturnsPong() throws IOException {
        byte[] request = encoder.encode(new RespArray(List.of(RespBulkString.of("PING"))));
        byte[] expected = encoder.encode(new RespSimpleString("PONG"));

        try (Socket client = new Socket("localhost", port)) {
            client.setSoTimeout(2000);
            OutputStream out = client.getOutputStream();
            InputStream in = client.getInputStream();

            out.write(request);
            out.flush();

            assertArrayEquals(expected, in.readNBytes(expected.length));
        }
    }

    @Test
    void pingWithArgumentReturnsBulkString() throws IOException {
        byte[] request = encoder.encode(new RespArray(List.of(
                RespBulkString.of("PING"),
                RespBulkString.of("hello")
        )));
        byte[] expected = encoder.encode(RespBulkString.of("hello"));

        try (Socket client = new Socket("localhost", port)) {
            client.setSoTimeout(2000);
            OutputStream out = client.getOutputStream();
            InputStream in = client.getInputStream();

            out.write(request);
            out.flush();

            assertArrayEquals(expected, in.readNBytes(expected.length));
        }
    }

    @Test
    void unknownCommandReturnsErrorAndKeepsConnectionOpen() throws IOException {
        byte[] unknownRequest = encoder.encode(new RespArray(List.of(RespBulkString.of("FOO"))));
        byte[] expectedError = encoder.encode(new RespError("ERR unknown command 'FOO'"));
        byte[] pingRequest = encoder.encode(new RespArray(List.of(RespBulkString.of("ping"))));
        byte[] expectedPong = encoder.encode(new RespSimpleString("PONG"));

        try (Socket client = new Socket("localhost", port)) {
            client.setSoTimeout(2000);
            OutputStream out = client.getOutputStream();
            InputStream in = client.getInputStream();

            out.write(unknownRequest);
            out.flush();
            assertArrayEquals(expectedError, in.readNBytes(expectedError.length));

            out.write(pingRequest);
            out.flush();
            assertArrayEquals(expectedPong, in.readNBytes(expectedPong.length));
        }
    }

    @Test
    void malformedTopLevelRequestReturnsErrorAndClosesConnection() throws IOException {
        byte[] request = encoder.encode(new RespSimpleString("PING"));
        byte[] expectedError = encoder.encode(
                new RespError("ERR Protocol error: expected array of bulk strings"));

        try (Socket client = new Socket("localhost", port)) {
            client.setSoTimeout(2000);
            OutputStream out = client.getOutputStream();
            InputStream in = client.getInputStream();

            out.write(request);
            out.flush();

            assertArrayEquals(expectedError, in.readNBytes(expectedError.length));
            assertEquals(-1, in.read(), "Expected server to close connection after malformed request");
        }
    }
}
