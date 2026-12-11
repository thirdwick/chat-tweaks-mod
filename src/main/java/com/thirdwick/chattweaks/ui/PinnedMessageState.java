package com.thirdwick.chattweaks.ui;

import com.thirdwick.chattweaks.chat.ChatMessage;

public final class PinnedMessageState {
    private static String formattedMessage;

    private PinnedMessageState() {
    }

    public static String getFormattedMessage() {
        return formattedMessage;
    }

    public static boolean isPinned(ChatMessage message) {
        return formattedMessage != null && formattedMessage.equals(format(message));
    }

    public static void toggle(ChatMessage message) {
        String formatted = format(message);
        formattedMessage = formatted.equals(formattedMessage) ? null : formatted;
    }

    private static String format(ChatMessage message) {
        return message.getComponent() == null ? message.getPlainText() : message.getComponent().getFormattedText();
    }
}
