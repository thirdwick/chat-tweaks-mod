package com.thirdwick.chattweaks.ui;

import cc.polyfrost.oneconfig.hud.BasicHud;
import cc.polyfrost.oneconfig.libs.universal.UMatrixStack;
import com.thirdwick.chattweaks.chat.ChatManager;
import com.thirdwick.chattweaks.chat.ChatMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;

public final class SearchHud extends BasicHud {
    private float lastDrawX;
    private float lastDrawY;
    private float lastDrawScale;

    public SearchHud() {
        super(false, 336, 22);
        showInChat = true;
        if (position != null) {
            position.setPosition(4.0F, new ScaledResolution(Minecraft.getMinecraft()).getScaledHeight() - 54.0F);
        }
    }

    @Override
    protected void draw(UMatrixStack matrices, float x, float y, float scale, boolean example) {
        if (!example && (!SearchState.isOpen() || ChatManager.getInstance().getActiveTab() != ChatMessage.Tab.ALL))
            return;
        lastDrawX = x;
        lastDrawY = y;
        lastDrawScale = scale;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);

        Gui.drawRect(0, 0, 254, 22, 0xD0000000);
        Gui.drawRect(1, 1, 253, 21, 0xFF202020);
        String text = example ? "Search: messages"
                : "Search: " + SearchState.getText() + (SearchState.isFocused() ? "_" : "");
        Minecraft.getMinecraft().fontRendererObj.drawStringWithShadow(text, 6, 7, 0xFFFFFF);

        int toggleX = 260;
        Gui.drawRect(toggleX, 0, 336, 22, 0xD0000000);
        String regex = SearchState.isRegex() ? "Regex: on" : "Regex: off";
        Minecraft.getMinecraft().fontRendererObj.drawStringWithShadow(regex, toggleX + 6, 7, 0xFFFFFF);
        GlStateManager.popMatrix();
    }

    @Override
    protected float getWidth(float scale, boolean example) {
        return 336.0F * scale;
    }

    @Override
    protected float getHeight(float scale, boolean example) {
        return 22.0F * scale;
    }

    public int hitAt(int mouseX, int mouseY) {
        if (!SearchState.isOpen() || ChatManager.getInstance().getActiveTab() != ChatMessage.Tab.ALL
                || lastDrawScale <= 0.0F)
            return -1;
        float localX = (mouseX - lastDrawX) / lastDrawScale;
        float localY = (mouseY - lastDrawY) / lastDrawScale;
        if (localX < 0.0F || localY < 0.0F || localY >= 22.0F)
            return -1;
        if (localX < 254)
            return 0;
        if (localX >= 260 && localX < 336)
            return 1;
        return -1;
    }
}
