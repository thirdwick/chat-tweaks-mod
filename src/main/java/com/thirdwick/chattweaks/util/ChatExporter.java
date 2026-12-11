package com.thirdwick.chattweaks.util;

import com.thirdwick.chattweaks.chat.ChatManager;
import com.thirdwick.chattweaks.chat.ChatMessage;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class ChatExporter {
    private static final Logger LOGGER = LogManager.getLogger("Chat Tweaks");

    private ChatExporter() {
    }

    public static void export(Minecraft minecraft, List<ChatMessage> messages) {
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.ROOT).format(new Date());
        Path directory = minecraft.mcDataDir.toPath().resolve("tarot").resolve("chatlogs");
        Path file = directory.resolve("chat-" + stamp + ".txt");
        try {
            Files.createDirectories(directory);
            StringBuilder output = new StringBuilder();
            for (ChatMessage message : messages) {
                output.append(ChatManager.stripFormatting(message.getDisplayComponent().getUnformattedText()))
                        .append(System.lineSeparator());
            }
            Files.write(file, output.toString().getBytes(StandardCharsets.UTF_8));
            ChatManager.getInstance().addLocal("\u00a77Chat exported to " + file.getFileName());
        } catch (IOException exception) {
            LOGGER.error("Unable to export chat history to {}", file, exception);
            ChatManager.getInstance().addLocal("\u00a7cChat export failed: " + exception.getMessage());
        }
    }
}
