package com.thirdwick.chattweaks.chat;

public final class ChatChannelRouter {
    private ChatChannelRouter() {
    }

    public static String route(String message, ChatMessage.Tab tab, String dmRecipient) {
        if (message == null || message.isEmpty() || message.charAt(0) == '/')
            return message;
        if (tab == ChatMessage.Tab.PARTY)
            return "/pc " + message;
        if (tab == ChatMessage.Tab.GUILD)
            return "/gc " + message;
        if (tab == ChatMessage.Tab.DM) {
            if (dmRecipient == null || dmRecipient.trim().isEmpty())
                return null;
            return "/msg " + dmRecipient + " " + message;
        }
        return message;
    }
}
