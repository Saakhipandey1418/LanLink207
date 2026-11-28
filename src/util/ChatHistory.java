
package util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ChatHistory {

    private static final String FOLDER = "chat_history";

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    public static synchronized void saveMessage(String message) {

        try {

            File folder = new File(FOLDER);

            if (!folder.exists()) {
                folder.mkdirs();
            }

            String fileName = LocalDate.now() + ".txt";

            File historyFile = new File(folder, fileName);

            try (BufferedWriter writer = new BufferedWriter(
                    new FileWriter(historyFile, true))) {

                String timestamp = LocalDateTime.now()
                        .format(TIME_FORMAT);

                writer.write("[" + timestamp + "] " + message);
                writer.newLine();
            }

        } catch (IOException e) {

            System.out.println(
                    "Unable to save chat history: " + e.getMessage());
        }
    }
}
