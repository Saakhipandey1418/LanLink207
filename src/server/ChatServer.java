
package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ConcurrentHashMap;
import util.ChatHistory;

public class ChatServer {

    private static final int PORT = 5000;

    private static final ConcurrentHashMap<String, ClientHandler> clients =
            new ConcurrentHashMap<>();

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    public static void main(String[] args) {

        System.out.println("================================");
        System.out.println("       LANLINK207 SERVER");
        System.out.println("================================");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            System.out.println("Server started successfully!");
            System.out.println("Waiting for clients...");
            System.out.println("Port: " + PORT);

            while (true) {

                Socket socket = serverSocket.accept();

                System.out.println("New client connected: "
                        + socket.getInetAddress());

                ClientHandler client = new ClientHandler(socket);

                Thread thread = new Thread(client);
                thread.start();
            }

        } catch (IOException e) {
            System.out.println("Server Error: " + e.getMessage());
        }
    }

    // Send a message to all connected clients
    public static void broadcast(String message) {

        for (ClientHandler client : clients.values()) {
            client.sendMessage(message);
        }
    }

    // Update online users list
    public static void updateOnlineUsers() {

        String users = String.join(",", clients.keySet());

        broadcast("USERS|" + users);
    }

    // Get current timestamp
    private static String getCurrentTime() {

        return LocalDateTime.now().format(TIME_FORMAT);
    }

    // Client Handler
    static class ClientHandler implements Runnable {

        private final Socket socket;

        private BufferedReader input;
        private PrintWriter output;

        private String username;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {

            try {

                input = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()));

                output = new PrintWriter(
                        socket.getOutputStream(), true);

                // Receive username
                username = input.readLine();

                if (username == null || username.trim().isEmpty()) {
                    return;
                }

                username = username.trim();

                if (username.contains("|")
                        || username.contains(" ")) {

                    sendMessage("ERROR|Username cannot contain spaces or |");
                    return;
                }

                // Check duplicate username
                if (clients.putIfAbsent(username, this) != null) {

                    sendMessage("ERROR|Username already taken.");
                    return;
                }

                sendMessage("WELCOME|" + username);

                System.out.println(username + " joined the server.");

                broadcast("SYSTEM|" + username + " joined the chat.");

                updateOnlineUsers();

                String message;

                // Receive messages continuously
                while ((message = input.readLine()) != null) {

                    if (message.equalsIgnoreCase("exit")) {
                        break;
                    }

                    if (message.trim().isEmpty()) {
                        continue;
                    }

                    String time = getCurrentTime();

                    // PRIVATE MESSAGING
                    if (message.startsWith("/w ")) {

                        String[] parts = message.split(" ", 3);

                        if (parts.length < 3
                                || parts[2].trim().isEmpty()) {

                            sendMessage(
                                    "SYSTEM|Usage: /w username message");

                            continue;
                        }

                        String receiverName = parts[1];
                        String privateText = parts[2];

                        ClientHandler receiver =
                                clients.get(receiverName);

                        if (receiver == null) {

                            sendMessage(
                                    "SYSTEM|User is not online.");

                        } else {

                            String privateMessage =
                                    "MESSAGE|" + time + "|[PRIVATE] "
                                    + username + " -> "
                                    + receiverName + ": "
                                    + privateText;
                                    ChatHistory.saveMessage(
                                        "[PRIVATE] " + username + " -> " +
                                            receiverName + ": " + privateText
                                        );
                            // Send to receiver
                            receiver.sendMessage(privateMessage);

                            // Send confirmation to sender only
                            if (receiver != this) {
                                sendMessage(privateMessage);
                            }
                        }

                    } else {

                        // PUBLIC / GROUP BROADCAST MESSAGE
                        String chatMessage =
                                "MESSAGE|" + time + "|"
                                + username + ": " + message;

                        System.out.println(
                                username + ": " + message);

                        broadcast(chatMessage);
                        ChatHistory.saveMessage(username + ": " + message);
                    }
                }

            } catch (IOException e) {

                System.out.println(
                        "Connection error: " + e.getMessage());

            } finally {

                // Remove disconnected client
                if (username != null
                        && clients.remove(username, this)) {

                    System.out.println(
                            username + " left the server.");

                    broadcast(
                            "SYSTEM|" + username + " left the chat.");

                    updateOnlineUsers();
                }

                try {
                    socket.close();
                } catch (IOException e) {
                    System.out.println(
                            "Error closing socket: " + e.getMessage());
                }
            }
        }

        // Send message to this client
        public synchronized void sendMessage(String message) {

            if (output != null) {
                output.println(message);
            }
        }
    }
}
