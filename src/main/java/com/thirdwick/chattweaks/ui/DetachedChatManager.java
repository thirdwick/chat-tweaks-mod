package com.thirdwick.chattweaks.ui;

import com.thirdwick.chattweaks.chat.ChatManager;
import com.thirdwick.chattweaks.chat.ChatMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class DetachedChatManager {
    private static final int PANE_WIDTH = 270;
    private static final int PANE_HEIGHT = 154;
    private static final int HEADER_HEIGHT = 16;
    private static final int LINE_HEIGHT = 9;
    private static final Map<ChatMessage.Tab, Pane> panes = new EnumMap<ChatMessage.Tab, Pane>(ChatMessage.Tab.class);
    private static Pane draggingPane;
    private static boolean mouseCaptured;
    private static int dragStartX;
    private static int dragStartY;
    private static int dragOriginX;
    private static int dragOriginY;

    private DetachedChatManager() {
    }

    public static boolean isDetached(ChatMessage.Tab tab) {
        return panes.containsKey(tab);
    }

    public static void detach(ChatMessage.Tab tab, int x, int y) {
        if (tab == ChatMessage.Tab.ALL)
            return;
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution resolution = new ScaledResolution(mc);
        Pane pane = new Pane(tab, x, y);
        clamp(pane, resolution);
        panes.put(tab, pane);
        ChatManager manager = ChatManager.getInstance();
        if (manager.getActiveTab() == tab)
            manager.selectTab(ChatMessage.Tab.ALL);
        manager.setInputTab(tab);
    }

    public static void dock(ChatMessage.Tab tab) {
        if (panes.remove(tab) != null) {
            draggingPane = null;
            ChatManager.getInstance().selectTab(tab);
        }
    }

    public static boolean beginMouseInteraction(int mouseX, int mouseY) {
        Pane pane = findPane(mouseX, mouseY);
        if (pane == null)
            return false;
        mouseCaptured = true;
        ChatManager.getInstance().setInputTab(pane.tab);

        if (pane.tab == ChatMessage.Tab.DM) {
            int barX = pane.x + 2;
            int barY = pane.y + pane.height - DmContactBar.HEIGHT - 2;
            DmContactBar.Layout layout = DmContactBar.createLayout(barX, barY, pane.width - 4, DmContactBar.HEIGHT,
                    ChatManager.getInstance().getDmContacts(), pane.contactOffset);
            DmContactBar.Hit contactHit = DmContactBar.hitAt(layout, mouseX, mouseY);
            if (contactHit != null) {
                pane.contactOffset = contactHit.getFirstContact();
                if (contactHit.getContact() != null) {
                    ChatManager.getInstance().selectDmContact(contactHit.getContact());
                }
                return true;
            }
        }

        if (mouseY < pane.y + HEADER_HEIGHT) {
            if (mouseX >= pane.x + pane.width - HEADER_HEIGHT) {
                dock(pane.tab);
                return true;
            }
            draggingPane = pane;
            dragStartX = mouseX;
            dragStartY = mouseY;
            dragOriginX = pane.x;
            dragOriginY = pane.y;
        }
        return true;
    }

    public static boolean finishMouseInteraction(int mouseX, int mouseY, ChatTabsHud tabs) {
        if (!mouseCaptured)
            return false;
        mouseCaptured = false;
        if (draggingPane == null)
            return true;
        Pane pane = draggingPane;
        draggingPane = null;
        int deltaX = mouseX - dragStartX;
        int deltaY = mouseY - dragStartY;
        if (Math.abs(deltaX) < 4 && Math.abs(deltaY) < 4)
            return true;
        if (tabs.isDockDropAt(mouseX, mouseY)) {
            dock(pane.tab);
            return true;
        }
        pane.x = dragOriginX + deltaX;
        pane.y = dragOriginY + deltaY;
        clamp(pane, new ScaledResolution(Minecraft.getMinecraft()));
        return true;
    }

    public static boolean scrollAt(int mouseX, int mouseY, int wheel) {
        Pane pane = findPane(mouseX, mouseY);
        if (pane == null || mouseY < pane.y + HEADER_HEIGHT)
            return false;
        if (pane.tab == ChatMessage.Tab.DM && mouseY >= pane.y + pane.height - DmContactBar.HEIGHT - 2) {
            pane.contactOffset += wheel > 0 ? -1 : 1;
            DmContactBar.Layout layout = DmContactBar.createLayout(pane.x + 2,
                    pane.y + pane.height - DmContactBar.HEIGHT - 2, pane.width - 4, DmContactBar.HEIGHT,
                    ChatManager.getInstance().getDmContacts(), pane.contactOffset);
            pane.contactOffset = layout.getFirstContact();
            return true;
        }
        pane.scrollOffset += wheel > 0 ? 3 : -3;
        pane.scrollOffset = Math.max(0, Math.min(pane.scrollOffset, getLines(pane).size()));
        return true;
    }

    public static void render() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null && !(mc.currentScreen instanceof GuiChat))
            return;
        if (draggingPane != null && Mouse.isButtonDown(0))
            updateDraggingPosition();
        for (Pane pane : panes.values())
            drawPane(pane);
    }

    private static void updateDraggingPosition() {
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution resolution = new ScaledResolution(mc);
        int mouseX = Mouse.getX() * resolution.getScaledWidth() / mc.displayWidth;
        int mouseY = resolution.getScaledHeight() - Mouse.getY() * resolution.getScaledHeight() / mc.displayHeight - 1;
        draggingPane.x = dragOriginX + mouseX - dragStartX;
        draggingPane.y = dragOriginY + mouseY - dragStartY;
        clamp(draggingPane, resolution);
    }

    private static void drawPane(Pane pane) {
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRendererObj;
        List<String> lines = getLines(pane);
        int contactBarHeight = pane.tab == ChatMessage.Tab.DM ? DmContactBar.HEIGHT + 2 : 0;
        int messageBottom = pane.y + pane.height - contactBarHeight;
        int visibleLines = Math.max(1, (messageBottom - pane.y - HEADER_HEIGHT - 6) / LINE_HEIGHT);
        int end = Math.max(0, lines.size() - pane.scrollOffset);
        int start = Math.max(0, end - visibleLines);

        Gui.drawRect(pane.x, pane.y, pane.x + pane.width, pane.y + pane.height, 0xD0000000);
        Gui.drawRect(pane.x, pane.y, pane.x + pane.width, pane.y + HEADER_HEIGHT, 0xEE202020);
        Gui.drawRect(pane.x, pane.y, pane.x + pane.width, pane.y + 1, 0xFF8A8A8A);
        font.drawStringWithShadow(labelFor(pane.tab) + " chat", pane.x + 5, pane.y + 4, 0xFFFFFF);
        font.drawStringWithShadow("x", pane.x + pane.width - 11, pane.y + 4, 0xFFCCCCCC);

        int lineY = messageBottom - LINE_HEIGHT - 3;
        for (int i = end - 1; i >= start; i--) {
            font.drawStringWithShadow(lines.get(i), pane.x + 5, lineY, 0xFFFFFF);
            lineY -= LINE_HEIGHT;
        }
        if (pane.scrollOffset > 0) {
            font.drawStringWithShadow("^", pane.x + pane.width - 10, pane.y + HEADER_HEIGHT + 3, 0xFFCCCCCC);
        }
        if (pane.tab == ChatMessage.Tab.DM) {
            DmContactBar.Layout layout = DmContactBar.createLayout(pane.x + 2,
                    pane.y + pane.height - DmContactBar.HEIGHT - 2, pane.width - 4, DmContactBar.HEIGHT,
                    ChatManager.getInstance().getDmContacts(), pane.contactOffset);
            pane.contactOffset = layout.getFirstContact();
            DmContactBar.draw(layout, ChatManager.getInstance().getSelectedDmContact());
        }
    }

    private static List<String> getLines(Pane pane) {
        ChatManager manager = ChatManager.getInstance();
        long revision = manager.getHistoryRevision(pane.tab);
        if (pane.cachedRevision == revision)
            return pane.cachedLines;
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRendererObj;
        int textWidth = pane.width - 10;
        List<String> lines = new ArrayList<String>();
        for (ChatMessage message : manager.snapshot()) {
            if (message.isHidden() || message.getTab() != pane.tab)
                continue;
            String formatted = message.getDisplayComponent().getFormattedText();
            List<String> wrapped = font.listFormattedStringToWidth(formatted, textWidth);
            if (wrapped.isEmpty())
                lines.add("");
            else
                lines.addAll(wrapped);
        }
        pane.cachedRevision = revision;
        pane.cachedLines = lines;
        return pane.cachedLines;
    }

    private static Pane findPane(int mouseX, int mouseY) {
        List<Pane> values = new ArrayList<Pane>(panes.values());
        for (int i = values.size() - 1; i >= 0; i--) {
            Pane pane = values.get(i);
            if (mouseX >= pane.x && mouseX < pane.x + pane.width && mouseY >= pane.y && mouseY < pane.y + pane.height)
                return pane;
        }
        return null;
    }

    private static void clamp(Pane pane, ScaledResolution resolution) {
        pane.x = Math.max(0, Math.min(pane.x, resolution.getScaledWidth() - pane.width));
        pane.y = Math.max(0, Math.min(pane.y, resolution.getScaledHeight() - pane.height));
    }

    private static String labelFor(ChatMessage.Tab tab) {
        switch (tab) {
        case PARTY:
            return "Party";
        case GUILD:
            return "Guild";
        case DM:
            return "DM";
        default:
            throw new IllegalArgumentException("Only non-All tabs can be detached");
        }
    }

    private static final class Pane {
        private final ChatMessage.Tab tab;
        private final int width = PANE_WIDTH;
        private final int height = PANE_HEIGHT;
        private int x;
        private int y;
        private int scrollOffset;
        private int contactOffset;
        private long cachedRevision = -1L;
        private List<String> cachedLines = new ArrayList<String>();

        private Pane(ChatMessage.Tab tab, int x, int y) {
            this.tab = tab;
            this.x = x;
            this.y = y;
        }
    }
}
