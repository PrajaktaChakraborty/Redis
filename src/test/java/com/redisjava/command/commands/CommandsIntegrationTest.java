package com.redisjava.command.commands;

import com.redisjava.command.CommandDispatcher;
import com.redisjava.network.TcpServer;
import com.redisjava.protocol.RespArray;
import com.redisjava.protocol.RespBulkString;
import com.redisjava.protocol.RespEncoder;
import com.redisjava.protocol.RespError;
import com.redisjava.protocol.RespInteger;
import com.redisjava.protocol.RespSimpleString;
import com.redisjava.protocol.RespValue;
import com.redisjava.store.InMemoryKeyValueStore;
import com.redisjava.store.KeyValueStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CommandsIntegrationTest {
    private final RespEncoder encoder = new RespEncoder();
    private ServerSocket serverSocket;
    private Thread serverThread;
    private int port;

    @BeforeEach
    void setUp() throws IOException {
        KeyValueStore store = new InMemoryKeyValueStore();
        CommandDispatcher dispatcher = new CommandDispatcher();
        dispatcher.register("PING", new PingCommand());
        dispatcher.register("ECHO", new EchoCommand());
        dispatcher.register("SET", new SetCommand(store));
        dispatcher.register("GET", new GetCommand(store));
        dispatcher.register("DEL", new DelCommand(store));
        dispatcher.register("EXISTS", new ExistsCommand(store));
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
        }, "commands-integration-test");
        serverThread.start();
    }

    @AfterEach
    void tearDown() throws IOException, InterruptedException {
        serverSocket.close();
        serverThread.join(2000);
        assertFalse(serverThread.isAlive(), "Server thread did not shut down cleanly");
    }

    private void assertCommandReply(Socket client, RespValue expected, String... parts) throws IOException {
        List<RespValue> elements = Arrays.stream(parts)
                .<RespValue>map(RespBulkString::of)
                .toList();
        byte[] request = encoder.encode(new RespArray(elements));
        byte[] expectedBytes = encoder.encode(expected);

        OutputStream out = client.getOutputStream();
        InputStream in = client.getInputStream();
        out.write(request);
        out.flush();

        assertArrayEquals(expectedBytes, in.readNBytes(expectedBytes.length));
    }

    @Test
    void echoReturnsBulkString() throws IOException {
        try (Socket client = new Socket("localhost", port)) {
            client.setSoTimeout(2000);
            assertCommandReply(client, RespBulkString.of("hello world"), "ECHO", "hello world");
        }
    }

    @Test
    void setAndGetAndMissingKey() throws IOException {
        try (Socket client = new Socket("localhost", port)) {
            client.setSoTimeout(2000);
            assertCommandReply(client, new RespSimpleString("OK"), "SET", "foo", "bar");
            assertCommandReply(client, RespBulkString.of("bar"), "GET", "foo");
            assertCommandReply(client, new RespSimpleString("OK"), "SET", "utf8", "café€");
            assertCommandReply(client, RespBulkString.of("café€"), "GET", "utf8");
            assertCommandReply(client, RespBulkString.nullValue(), "GET", "missing");
        }
    }

    @Test
    void delRemovesKeysAndCountsOnlyDeleted() throws IOException {
        try (Socket client = new Socket("localhost", port)) {
            client.setSoTimeout(2000);
            assertCommandReply(client, new RespSimpleString("OK"), "SET", "k1", "v1");
            assertCommandReply(client, new RespSimpleString("OK"), "SET", "k2", "v2");

            assertCommandReply(client, new RespInteger(1), "DEL", "k1");
            assertCommandReply(client, RespBulkString.nullValue(), "GET", "k1");

            assertCommandReply(client, new RespInteger(1), "DEL", "k1", "k2", "k2", "missing");
            assertCommandReply(client, RespBulkString.nullValue(), "GET", "k2");
        }
    }

    @Test
    void existsCountsEachExistingArgumentOccurrence() throws IOException {
        try (Socket client = new Socket("localhost", port)) {
            client.setSoTimeout(2000);
            assertCommandReply(client, new RespInteger(0), "EXISTS", "a");

            assertCommandReply(client, new RespSimpleString("OK"), "SET", "a", "1");
            assertCommandReply(client, new RespSimpleString("OK"), "SET", "b", "2");

            assertCommandReply(client, new RespInteger(1), "EXISTS", "a", "missing");
            assertCommandReply(client, new RespInteger(3), "EXISTS", "a", "a", "b", "missing");
        }
    }

    @Test
    void wrongArgumentCountsReturnExpectedErrors() throws IOException {
        try (Socket client = new Socket("localhost", port)) {
            client.setSoTimeout(2000);
            assertCommandReply(client,
                    new RespError("ERR wrong number of arguments for 'echo' command"),
                    "ECHO");
            assertCommandReply(client,
                    new RespError("ERR wrong number of arguments for 'echo' command"),
                    "ECHO", "a", "b");
            assertCommandReply(client,
                    new RespError("ERR wrong number of arguments for 'set' command"),
                    "SET", "only-key");
            assertCommandReply(client,
                    new RespError("ERR wrong number of arguments for 'set' command"),
                    "SET", "k", "v", "extra");
            assertCommandReply(client,
                    new RespError("ERR wrong number of arguments for 'get' command"),
                    "GET");
            assertCommandReply(client,
                    new RespError("ERR wrong number of arguments for 'get' command"),
                    "GET", "k1", "k2");
            assertCommandReply(client,
                    new RespError("ERR wrong number of arguments for 'del' command"),
                    "DEL");
            assertCommandReply(client,
                    new RespError("ERR wrong number of arguments for 'exists' command"),
                    "EXISTS");
        }
    }
}
