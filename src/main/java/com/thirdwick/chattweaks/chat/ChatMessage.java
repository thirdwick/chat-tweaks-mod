package com.thirdwick.chattweaks.chat;

import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ChatMessage {
    public enum Tab {
        ALL, PARTY, GUILD, DM
    }

    private final long id;
    private long receivedAt;
    private final String plainText;
    private final IChatComponent component;
    private final String sender;
    private final Tab tab;
    private final boolean local;
    private final List<String> wrappedLines = new ArrayList<String>();
    private int repetitions = 1;
    private boolean hidden;

    public ChatMessage(long id, long receivedAt, IChatComponent component, String plainText, String sender, Tab tab,
            boolean local) {
        this.id = id;
        this.receivedAt = receivedAt;
        this.component = component;
        this.plainText = plainText;
        this.sender = sender;
        this.tab = tab;
        this.local = local;
    }

    public long getId() {
        return id;
    }

    public long getReceivedAt() {
        return receivedAt;
    }

    public String getPlainText() {
        return plainText;
    }

    public IChatComponent getComponent() {
        return component;
    }

    public String getSender() {
        return sender;
    }

    public Tab getTab() {
        return tab;
    }

    public boolean isLocal() {
        return local;
    }

    public int getRepetitions() {
        return repetitions;
    }

    public boolean isHidden() {
        return hidden;
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
    }

    public List<String> getWrappedLines() {
        return Collections.unmodifiableList(wrappedLines);
    }

    public void addWrappedLine(String line) {
        wrappedLines.add(line);
    }

    public void incrementRepetitions(long receivedAt) {
        repetitions++;
        this.receivedAt = receivedAt;
    }

    public IChatComponent getDisplayComponent() {
        if (repetitions < 2)
            return component;
        IChatComponent display = component.createCopy();
        ChatComponentText suffix = new ChatComponentText(" (x" + repetitions + ")");
        suffix.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GRAY));
        display.appendSibling(suffix);
        return display;
    }
}
