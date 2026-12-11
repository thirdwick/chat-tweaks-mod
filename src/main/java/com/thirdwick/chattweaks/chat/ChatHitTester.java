package com.thirdwick.chattweaks.chat;

import com.thirdwick.chattweaks.config.ChatTweaksConfig;
import com.thirdwick.chattweaks.mixin.GuiNewChatAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.ScaledResolution;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;

public final class ChatHitTester {
    private static final Logger LOGGER = LogManager.getLogger("Chat Tweaks");
    private static long lastLoggedId = Long.MIN_VALUE;

    private ChatHitTester() {
    }

    public static Hit hitTest(int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.ingameGUI == null || !(mc.currentScreen instanceof GuiChat))
            return null;

        GuiNewChat chat = mc.ingameGUI.getChatGUI();
        ScaledResolution resolution = new ScaledResolution(mc);
        float additionalScale = Math.max(0.5F, Math.min(1.5F, ChatTweaksConfig.additionalTextScale / 100.0F));
        int adjustedX = (int) (mouseX / additionalScale);
        int adjustedYFromBottom = (int) ((resolution.getScaledHeight() - mouseY) / additionalScale);
        float chatScale = chat.getChatScale();
        int horizontalOffset = ChatTweaksConfig.playerHeads ? (int) (8.0F * chatScale) : 0;
        int chatX = (int) Math.floor((adjustedX - horizontalOffset - 3.0F) / chatScale);
        int chatY = (int) Math.floor((adjustedYFromBottom - 27.0F) / chatScale);
        int minimumX = ChatTweaksConfig.playerHeads ? -1 : 0;
        if (chatX < minimumX || chatX > Math.floor(chat.getChatWidth() / chatScale) || chatY < 0)
            return null;
        GuiNewChatAccessor accessor = (GuiNewChatAccessor) chat;
        List<ChatLine> lines = new java.util.ArrayList<ChatLine>();
        ChatManager manager = ChatManager.getInstance();
        for (ChatLine line : accessor.chattweaks$getDrawnChatLines()) {
            if (manager.isVisible(line))
                lines.add(line);
        }
        int visibleCount = Math.min(chat.getLineCount(), lines.size());
        if (chatY >= mc.fontRendererObj.FONT_HEIGHT * visibleCount + visibleCount)
            return null;
        int lineIndex = chatY / mc.fontRendererObj.FONT_HEIGHT + accessor.chattweaks$getScrollPos();
        if (lineIndex < 0 || lineIndex >= lines.size())
            return null;
        ChatLine matchedLine = lines.get(lineIndex);
        ChatMessage message = manager.messageFor(matchedLine);

        if (message != null && message.getId() != lastLoggedId) {
            lastLoggedId = message.getId();
            LOGGER.debug("Hovered chat message: {}", message.getPlainText());
        }
        String wrappedText = matchedLine.getChatComponent().getUnformattedText();
        return new Hit(message, matchedLine, wrappedText, mouseX, mouseY);
    }

    public static final class Hit {
        private final ChatMessage message;
        private final ChatLine line;
        private final String wrappedText;
        private final int mouseX;
        private final int mouseY;

        private Hit(ChatMessage message, ChatLine line, String wrappedText, int mouseX, int mouseY) {
            this.message = message;
            this.line = line;
            this.wrappedText = wrappedText;
            this.mouseX = mouseX;
            this.mouseY = mouseY;
        }

        public ChatMessage getMessage() {
            return message;
        }

        public ChatLine getLine() {
            return line;
        }

        public String getWrappedText() {
            return wrappedText;
        }

        public int getMouseX() {
            return mouseX;
        }

        public int getMouseY() {
            return mouseY;
        }
    }
}
