package com.redisjava.network;

import com.redisjava.command.Command;
import com.redisjava.command.CommandDispatcher;
import com.redisjava.protocol.RespArray;
import com.redisjava.protocol.RespBulkString;
import com.redisjava.protocol.RespEncoder;
import com.redisjava.protocol.RespError;
import com.redisjava.protocol.RespParser;
import com.redisjava.protocol.RespProtocolException;
import com.redisjava.protocol.RespValue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public class TcpServer {
    private static final String EXPECTED_ARRAY_ERROR =
            "ERR Protocol error: expected array of bulk strings";

    private final CommandDispatcher dispatcher;
    private final RespEncoder encoder = new RespEncoder();

    public TcpServer(CommandDispatcher dispatcher) {
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher must not be null");
    }

    public void run(int port) throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            run(serverSocket);
        }
    }

    public void run(ServerSocket serverSocket) throws IOException {
        Objects.requireNonNull(serverSocket, "serverSocket must not be null");
        while (!serverSocket.isClosed()) {
            try (Socket clientSocket = serverSocket.accept()) {
                handleClient(clientSocket);
            } catch (SocketException e) {
                if (serverSocket.isClosed()) {
                    break;
                }
                throw e;
            }
        }
    }

    private void handleClient(Socket clientSocket) {
        String clientAddress = String.valueOf(clientSocket.getRemoteSocketAddress());
        System.out.println("Client connected: " + clientAddress);
        RespParser parser = new RespParser();
        byte[] buffer = new byte[1024];
        try {
            InputStream in = clientSocket.getInputStream();
            OutputStream out = clientSocket.getOutputStream();
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                parser.feed(buffer, bytesRead);
                while (true) {
                    Optional<RespValue> maybeValue = parser.tryParseNext();
                    if (maybeValue.isEmpty()) {
                        break;
                    }
                    Command command = toCommand(maybeValue.get());
                    if (command == null) {
                        writeResponse(out, new RespError(EXPECTED_ARRAY_ERROR));
                        return;
                    }
                    RespValue response = dispatcher.dispatch(command);
                    writeResponse(out, response);
                }
            }
        } catch (RespProtocolException e) {
            try {
                String message = e.getMessage() == null ? "malformed request" : e.getMessage();
                String safeMessage = message.replace('\r', ' ').replace('\n', ' ');
                writeResponse(clientSocket.getOutputStream(),
                        new RespError("ERR Protocol error: " + safeMessage));
            } catch (IOException ignored) {
                // Best-effort error reply before closing client connection.
            }
        } catch (IOException e) {
            // Client disconnected abruptly or I/O failed; continue serving next client.
        } finally {
            System.out.println("Client disconnected: " + clientAddress);
        }
    }

    private Command toCommand(RespValue value) {
        if (!(value instanceof RespArray(List<RespValue> elements))
                || elements == null
                || elements.isEmpty()) {
            return null;
        }
        String name = null;
        List<String> args = new ArrayList<>(Math.max(0, elements.size() - 1));
        for (int i = 0; i < elements.size(); i++) {
            RespValue element = elements.get(i);
            if (!(element instanceof RespBulkString(byte[] bytes)) || bytes == null) {
                return null;
            }
            String text = new String(bytes, StandardCharsets.UTF_8);
            if (i == 0) {
                name = text.toUpperCase(Locale.ROOT);
            } else {
                args.add(text);
            }
        }
        return new Command(name, args);
    }

    private void writeResponse(OutputStream out, RespValue response) throws IOException {
        out.write(encoder.encode(response));
        out.flush();
    }
}
