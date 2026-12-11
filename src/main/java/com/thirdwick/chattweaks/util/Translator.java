package com.thirdwick.chattweaks.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.thirdwick.chattweaks.chat.ChatManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class Translator {
    private static final Logger LOGGER = LogManager.getLogger("Chat Tweaks");

    private Translator() {
    }

    public static void translate(final String plainText, final String language) {
        if (language == null || !language.matches("[A-Za-z-]{2,12}")) {
            ChatManager.getInstance().addLocal("\u00a7cTranslation failed: invalid target language.");
            return;
        }
        Thread request = new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection connection = null;
                try {
                    String query = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl="
                            + URLEncoder.encode(language, "UTF-8") + "&dt=t&q=" + URLEncoder.encode(plainText, "UTF-8");
                    connection = (HttpURLConnection) new URL(query).openConnection();
                    connection.setRequestMethod("GET");
                    connection.setConnectTimeout(10000);
                    connection.setReadTimeout(10000);
                    connection.setRequestProperty("User-Agent", "ChatTweaks/1.0");
                    int status = connection.getResponseCode();
                    if (status < 200 || status >= 300) {
                        throw new IOException("translation service returned HTTP " + status);
                    }
                    String response = readFully(connection.getInputStream());
                    String translated = parseTranslation(response);
                    MinecraftTask.runOnClient(new Runnable() {
                        @Override
                        public void run() {
                            ChatManager.getInstance().addLocal("\u00a7b[Translated] \u00a7f" + translated);
                        }
                    });
                } catch (IOException exception) {
                    LOGGER.warn("Chat Tweaks translation request failed", exception);
                    MinecraftTask.runOnClient(new Runnable() {
                        @Override
                        public void run() {
                            ChatManager.getInstance().addLocal("\u00a7cTranslation failed: " + exception.getMessage());
                        }
                    });
                } finally {
                    if (connection != null)
                        connection.disconnect();
                }
            }
        }, "Chat Tweaks translation");
        request.setDaemon(true);
        request.start();
    }

    private static String readFully(InputStream stream) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder result = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null)
                result.append(line);
            return result.toString();
        }
    }

    private static String parseTranslation(String response) throws IOException {
        JsonElement parsed;
        try {
            parsed = new JsonParser().parse(response);
            JsonArray segments = parsed.getAsJsonArray().get(0).getAsJsonArray();
            StringBuilder result = new StringBuilder();
            for (JsonElement segment : segments) {
                JsonElement translated = segment.getAsJsonArray().get(0);
                if (!translated.isJsonNull())
                    result.append(translated.getAsString());
            }
            return result.toString();
        } catch (RuntimeException exception) {
            throw new IOException("translation service returned an invalid response", exception);
        }
    }

    private static final class MinecraftTask {
        private static void runOnClient(Runnable task) {
            net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(task);
        }
    }
}
