package com.thirdwick.chattweaks.ui;

import cc.polyfrost.oneconfig.hud.BasicHud;
import cc.polyfrost.oneconfig.libs.universal.UMatrixStack;
import cc.polyfrost.oneconfig.config.core.OneColor;
import com.thirdwick.chattweaks.config.ChatTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.gui.FontRenderer;

import java.util.Collections;
import java.util.List;

public final class PinnedMessageHud extends BasicHud {
    public PinnedMessageHud() {
        super(false, 320, 26);
        showInChat = true;
        if (position != null)
            position.setPosition(8.0F, 8.0F);
    }

    @Override
    protected void draw(UMatrixStack matrices, float x, float y, float scale, boolean example) {
        String message = getDisplayText(example);
        if (message == null)
            return;

        Layout layout = createLayout(message);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);
        Gui.drawRect(-5, -5, (int) Math.ceil(layout.visualWidth + 13.0F), (int) Math.ceil(layout.visualHeight + 13.0F),
                backgroundColor());
        GlStateManager.pushMatrix();
        GlStateManager.translate(4.0F, 4.0F, 0.0F);
        GlStateManager.scale(layout.textScale, layout.textScale, 1.0F);
        FontRenderer font = Minecraft.getMinecraft().fontRendererObj;
        for (int i = 0; i < layout.lines.size(); i++) {
            font.drawStringWithShadow(layout.lines.get(i), 0, i * font.FONT_HEIGHT, 0xFFFFFF);
        }
        GlStateManager.popMatrix();
        GlStateManager.popMatrix();
    }

    @Override
    protected float getWidth(float scale, boolean example) {
        String message = getDisplayText(example);
        return message == null ? 0.0F : (createLayout(message).visualWidth + 8.0F) * scale;
    }

    @Override
    protected float getHeight(float scale, boolean example) {
        String message = getDisplayText(example);
        if (message == null)
            return 0.0F;
        Layout layout = createLayout(message);
        return (layout.visualHeight + 8.0F) * scale;
    }

    private String getDisplayText(boolean example) {
        String message = PinnedMessageState.getFormattedMessage();
        if (message == null) {
            if (!example)
                return null;
            message = "Example message with \u00a7bformatting\u00a7r that wraps when needed.";
        }
        String prefix = ChatTweaksConfig.pinnedMessagePrefix;
        if (prefix == null || prefix.isEmpty())
            return message;
        return "\u00a7" + prefixColorCode() + prefix + " \u00a7r" + message;
    }

    private Layout createLayout(String message) {
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRendererObj;
        int availableWidth = Math.max(1, new ScaledResolution(mc).getScaledWidth() - 24);
        int configuredWidth = Math.max(1, ChatTweaksConfig.pinnedWrapWidth);
        int wrapWidth = Math.min(configuredWidth, availableWidth);
        float textScale = Math.max(0.5F, Math.min(2.0F, ChatTweaksConfig.pinnedTextScale / 100.0F));
        int baseWrapWidth = Math.max(1, (int) Math.floor(wrapWidth / textScale));
        int textWidth = Math.max(1, Math.min(baseWrapWidth, font.getStringWidth(message)));
        List<String> lines = font.listFormattedStringToWidth(message, textWidth);
        if (lines.isEmpty())
            lines = Collections.singletonList("");
        float visualWidth = textWidth * textScale;
        float visualHeight = lines.size() * font.FONT_HEIGHT * textScale;
        return new Layout(visualWidth, visualHeight, textScale, lines);
    }

    private int backgroundColor() {
        int opacity = Math.max(0, Math.min(100, ChatTweaksConfig.pinnedBackgroundOpacity)) * 255 / 100;
        OneColor color = ChatTweaksConfig.pinnedBackgroundColor;
        int rgb = color == null ? 0 : color.getRGB();
        return (rgb & 0x00FFFFFF) | (opacity << 24);
    }

    private char prefixColorCode() {
        switch (ChatTweaksConfig.pinnedPrefixColor) {
        case 1:
            return '6';
        case 2:
            return 'f';
        case 3:
            return 'b';
        case 4:
            return 'a';
        case 5:
            return 'c';
        case 6:
            return 'd';
        default:
            return 'e';
        }
    }

    private static final class Layout {
        private final float visualWidth;
        private final float visualHeight;
        private final float textScale;
        private final List<String> lines;

        private Layout(float visualWidth, float visualHeight, float textScale, List<String> lines) {
            this.visualWidth = visualWidth;
            this.visualHeight = visualHeight;
            this.textScale = textScale;
            this.lines = lines;
        }
    }
}
