package com.thirdwick.chattweaks.ui;

import com.thirdwick.chattweaks.chat.ChatManager;

public final class SearchState {
    private static boolean open;
    private static boolean focused;
    private static boolean regex;
    private static String text = "";

    private SearchState() {
    }

    public static boolean isOpen() {
        return open;
    }

    public static boolean isFocused() {
        return focused;
    }

    public static boolean isRegex() {
        return regex;
    }

    public static String getText() {
        return text;
    }

    public static void open() {
        open = true;
        focused = true;
    }

    public static void close() {
        open = false;
        focused = false;
        text = "";
        updateManager();
    }

    public static void setFocused(boolean focused) {
        SearchState.focused = focused;
    }

    public static void toggleRegex() {
        regex = !regex;
        updateManager();
    }

    public static void setText(String text) {
        SearchState.text = text == null ? "" : text;
        updateManager();
    }

    private static void updateManager() {
        ChatManager.getInstance().setSearch(text, regex);
    }
}
