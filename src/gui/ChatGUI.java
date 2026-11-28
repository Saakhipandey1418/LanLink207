
package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.net.Socket;

public class ChatGUI extends JFrame {

    private static final String SERVER_IP = "172.18.131.133";
    private static final int PORT = 5000;

    private final Color BG = new Color(18, 22, 32);
    private final Color PANEL = new Color(27, 33, 46);
    private final Color ACCENT = new Color(91, 112, 245);
    private final Color WHITE = new Color(238, 241, 248);
    private final Color MUTED = new Color(153, 163, 184);

    private JTextArea chatArea;
    private JTextField messageField;
    private DefaultListModel<String> usersModel;
    private PrintWriter output;
    private BufferedReader input;

    public ChatGUI(String username) {

        setTitle("LANLink207 | " + username);
        setSize(900, 600);
        setMinimumSize(new Dimension(700, 450));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL);
        header.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel brand = new JLabel("LANLink207");
        brand.setFont(new Font("Arial", Font.BOLD, 23));
        brand.setForeground(WHITE);

        JLabel subtitle = new JLabel("PRIVATE LAN MESSAGING");
        subtitle.setFont(new Font("Arial", Font.PLAIN, 11));
        subtitle.setForeground(MUTED);

        JPanel heading = new JPanel(new GridLayout(2, 1, 0, 4));
        heading.setOpaque(false);
        heading.add(brand);
        heading.add(subtitle);

        JLabel userLabel = new JLabel("●  " + username);
        userLabel.setForeground(new Color(100, 220, 155));
        userLabel.setFont(new Font("Arial", Font.BOLD, 14));

        header.add(heading, BorderLayout.WEST);
        header.add(userLabel, BorderLayout.EAST);

        // Chat Area
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setFont(new Font("Arial", Font.PLAIN, 15));
        chatArea.setForeground(WHITE);
        chatArea.setBackground(BG);
        chatArea.setBorder(new EmptyBorder(20, 20, 20, 20));

        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(null);
        chatScroll.getViewport().setBackground(BG);

        // Online Users Sidebar
        JPanel sidebar = new JPanel(new BorderLayout(0, 15));
        sidebar.setPreferredSize(new Dimension(205, 0));
        sidebar.setBackground(PANEL);
        sidebar.setBorder(new EmptyBorder(22, 16, 16, 16));

        JLabel onlineTitle = new JLabel("ONLINE MEMBERS");
        onlineTitle.setForeground(MUTED);
        onlineTitle.setFont(new Font("Arial", Font.BOLD, 12));

        usersModel = new DefaultListModel<>();
        JList<String> usersList = new JList<>(usersModel);
        usersList.setBackground(PANEL);
        usersList.setForeground(WHITE);
        usersList.setFont(new Font("Arial", Font.PLAIN, 14));
        usersList.setSelectionBackground(ACCENT);

        sidebar.add(onlineTitle, BorderLayout.NORTH);
        sidebar.add(new JScrollPane(usersList), BorderLayout.CENTER);

        // Message Input
        JPanel bottom = new JPanel(new BorderLayout(12, 0));
        bottom.setBackground(PANEL);
        bottom.setBorder(new EmptyBorder(16, 18, 16, 18));

        messageField = new JTextField();
        messageField.setFont(new Font("Arial", Font.PLAIN, 15));
        messageField.setForeground(WHITE);
        messageField.setBackground(new Color(39, 46, 62));
        messageField.setCaretColor(WHITE);
        messageField.setBorder(new EmptyBorder(13, 14, 13, 14));

        JButton sendButton = new JButton("SEND");
        sendButton.setFont(new Font("Arial", Font.BOLD, 13));
        sendButton.setForeground(Color.WHITE);
        sendButton.setBackground(ACCENT);
        sendButton.setFocusPainted(false);
        sendButton.setBorder(new EmptyBorder(12, 24, 12, 24));
        sendButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

        bottom.add(messageField, BorderLayout.CENTER);
        bottom.add(sendButton, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(chatScroll, BorderLayout.CENTER);
        add(sidebar, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        sendButton.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());

        connectToServer(username);
    }

    private void connectToServer(String username) {

        try {
            Socket socket = new Socket(SERVER_IP, PORT);

            input = new BufferedReader(
                new InputStreamReader(socket.getInputStream()));

            output = new PrintWriter(
                socket.getOutputStream(), true);

            output.println(username);

            chatArea.append("Welcome to LANLink207, " + username + "!\n");
            chatArea.append("You are connected to the chat server.\n");
            chatArea.append("Use /w username message for private chat.\n\n");

            Thread receiver = new Thread(() -> {

                try {
                    String message;

                    while ((message = input.readLine()) != null) {
                        final String received = message;

                        SwingUtilities.invokeLater(() ->
                            displayMessage(received));
                    }

                } catch (IOException e) {
                    SwingUtilities.invokeLater(() ->
                        chatArea.append("\nDisconnected from server.\n"));
                }
            });

            receiver.setDaemon(true);
            receiver.start();

        } catch (IOException e) {

            JOptionPane.showMessageDialog(this,
                "Cannot connect to server. Start the server first.");
            System.exit(0);
        }
    }

    private void displayMessage(String message) {

        if (message.startsWith("USERS|")) {

            usersModel.clear();
            String users = message.substring(6);

            if (!users.isEmpty()) {
                for (String user : users.split(",")) {
                    usersModel.addElement("●  " + user);
                }
            }

        } else if (message.startsWith("MESSAGE|")) {

            String[] parts = message.split("\\|", 3);

            if (parts.length == 3) {
                chatArea.append("[" + parts[1] + "]  "
                    + parts[2] + "\n\n");
            }

        } else if (message.startsWith("SYSTEM|")) {

            chatArea.append("• " + message.substring(7) + "\n\n");
        }

        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    private void sendMessage() {

        String message = messageField.getText().trim();

        if (!message.isEmpty() && output != null) {
            output.println(message);
            messageField.setText("");
        }
    }

    public static void main(String[] args) {

        String username = JOptionPane.showInputDialog(
            null,
            "Enter your username:",
            "LANLink207 Login",
            JOptionPane.PLAIN_MESSAGE
        );

        if (username == null || username.trim().isEmpty()) {
            return;
        }

        SwingUtilities.invokeLater(() ->
            new ChatGUI(username.trim()).setVisible(true));
    }
}
