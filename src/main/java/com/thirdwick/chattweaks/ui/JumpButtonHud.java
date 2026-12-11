package com.thirdwick.chattweaks.ui;

import cc.polyfrost.oneconfig.hud.BasicHud;
import cc.polyfrost.oneconfig.libs.universal.UMatrixStack;
import com.thirdwick.chattweaks.mixin.GuiNewChatAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;

public final class JumpButtonHud extends BasicHud {
    private float lastDrawX;
    private float lastDrawY;
    private float lastDrawScale;

    public JumpButtonHud() {
        super(false, 72, 18);
        showInChat = true;
        Minecraft mc = Minecraft.getMinecraft();
        if (position != null && mc.ingameGUI != null) {
            GuiNewChat chat = mc.ingameGUI.getChatGUI();
            float chatWidth = chat.getChatWidth() * chat.getChatScale();
            position.setPosition(Math.max(4.0F, chatWidth - 76.0F), new ScaledResolution(mc).getScaledHeight() - 58.0F);
        }
    }

    @Override
    protected void draw(UMatrixStack matrices, float x, float y, float scale, boolean example) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!example) {
            if (!(mc.currentScreen instanceof GuiChat) || mc.ingameGUI == null
                    || ((GuiNewChatAccessor) mc.ingameGUI.getChatGUI()).chattweaks$getScrollPos() <= 0)
                return;
        }
        lastDrawX = x;
        lastDrawY = y;
        lastDrawScale = scale;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);
        Gui.drawRect(0, 0, 72, 16, 0xCC111111);
        int labelWidth = mc.fontRendererObj.getStringWidth("V");
        mc.fontRendererObj.drawStringWithShadow("V", (72 - labelWidth) / 2, 4, 0xFFFFFF);
        GlStateManager.popMatrix();
    }

    @Override
    protected float getWidth(float scale, boolean example) {
        return 72.0F * scale;
    }

    @Override
    protected float getHeight(float scale, boolean example) {
        return 16.0F * scale;
    }

    public boolean jumpAt(int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!(mc.currentScreen instanceof GuiChat) || lastDrawScale <= 0.0F || mc.ingameGUI == null)
            return false;
        if (((GuiNewChatAccessor) mc.ingameGUI.getChatGUI()).chattweaks$getScrollPos() <= 0)
            return false;
        float localX = (mouseX - lastDrawX) / lastDrawScale;
        float localY = (mouseY - lastDrawY) / lastDrawScale;
        if (localX < 0.0F || localX >= 72.0F || localY < 0.0F || localY >= 16.0F)
            return false;
        GuiNewChat chat = mc.ingameGUI.getChatGUI();
        ((GuiNewChatAccessor) chat).chattweaks$setScrollPos(0);
        chat.scroll(0);
        return true;
    }
}
