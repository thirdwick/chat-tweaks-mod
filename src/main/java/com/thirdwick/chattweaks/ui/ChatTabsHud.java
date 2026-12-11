package com.thirdwick.chattweaks.ui;

import cc.polyfrost.oneconfig.hud.BasicHud;
import cc.polyfrost.oneconfig.libs.universal.UMatrixStack;
import com.thirdwick.chattweaks.chat.ChatManager;
import com.thirdwick.chattweaks.chat.ChatMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.renderer.GlStateManager;

import java.util.ArrayList;
import java.util.List;

public final class ChatTabsHud extends BasicHud {
    private float lastDrawX;
    private float lastDrawY;
    private float lastDrawScale;
    private ChatMessage.Tab draggingTab;
    private int dragStartX;
    private int dragStartY;
    private int dmContactOffset;

    public ChatTabsHud() {
        super(false, 260, 18);
        showInChat = true;
        if (position != null) {
            position.setPosition(6.0F,
                    new net.minecraft.client.gui.ScaledResolution(Minecraft.getMinecraft()).getScaledHeight() - 200.0F);
        }
    }

    @Override
    protected void draw(UMatrixStack matrices, float x, float y, float scale, boolean example) {
        if (!example && !(Minecraft.getMinecraft().currentScreen instanceof GuiChat))
            return;
        Minecraft mc = Minecraft.getMinecraft();
        lastDrawX = x;
        lastDrawY = y;
        lastDrawScale = scale;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);
        List<ChatMessage.Tab> dockedTabs = getDockedTabs();
        for (int i = 0; i < dockedTabs.size(); i++) {
            ChatMessage.Tab tab = dockedTabs.get(i);
            boolean selected = ChatManager.getInstance().getActiveTab() == tab;
            int color = selected ? 0xCC345B7E : 0xAA111111;
            float buttonX = i * 48.0F;
            Gui.drawRect((int) buttonX, 0, (int) (buttonX + 46.0F), 16, color);
            String label = labelFor(tab);
            int unread = ChatManager.getInstance().getUnread(tab);
            if (unread > 0)
                label += " (" + unread + ")";
            mc.fontRendererObj.drawStringWithShadow(label, (int) buttonX + 4, 4, selected ? 0xFFFFFF : 0xCCCCCC);
        }
        if (isDmSelectorVisible()) {
            DmContactBar.Layout layout = DmContactBar.createLayout(0, 18, DmContactBar.WIDTH, DmContactBar.HEIGHT,
                    ChatManager.getInstance().getDmContacts(), dmContactOffset);
            dmContactOffset = layout.getFirstContact();
            DmContactBar.draw(layout, ChatManager.getInstance().getSelectedDmContact());
        }
        GlStateManager.popMatrix();
    }

    @Override
    protected float getWidth(float scale, boolean example) {
        float width = 48.0F * getDockedTabs().size();
        if (isDmSelectorVisible())
            width = Math.max(width, DmContactBar.WIDTH);
        return width * scale;
    }

    @Override
    protected float getHeight(float scale, boolean example) {
        return (isDmSelectorVisible() ? 18.0F + DmContactBar.HEIGHT : 16.0F) * scale;
    }

    public boolean selectAt(int mouseX, int mouseY) {
        ChatMessage.Tab tab = tabAt(mouseX, mouseY);
        if (tab == null)
            return false;
        ChatManager.getInstance().selectTab(tab);
        return true;
    }

    public boolean beginMouseInteraction(int mouseX, int mouseY) {
        ChatMessage.Tab tab = tabAt(mouseX, mouseY);
        if (tab == null)
            return false;
        draggingTab = tab;
        dragStartX = mouseX;
        dragStartY = mouseY;
        return true;
    }

    public boolean handleDmContactInputAt(int mouseX, int mouseY) {
        if (!isDmSelectorVisible() || lastDrawScale <= 0.0F)
            return false;
        float localX = (mouseX - lastDrawX) / lastDrawScale;
        float localY = (mouseY - lastDrawY) / lastDrawScale;
        DmContactBar.Layout layout = DmContactBar.createLayout(0, 18, DmContactBar.WIDTH, DmContactBar.HEIGHT,
                ChatManager.getInstance().getDmContacts(), dmContactOffset);
        DmContactBar.Hit hit = DmContactBar.hitAt(layout, (int) localX, (int) localY);
        if (hit == null)
            return false;
        dmContactOffset = hit.getFirstContact();
        if (hit.getContact() != null)
            ChatManager.getInstance().selectDmContact(hit.getContact());
        return true;
    }

    public boolean finishMouseInteraction(int mouseX, int mouseY) {
        if (draggingTab == null)
            return false;
        ChatMessage.Tab tab = draggingTab;
        draggingTab = null;
        int deltaX = mouseX - dragStartX;
        int deltaY = mouseY - dragStartY;
        if (tab != ChatMessage.Tab.ALL && Math.abs(deltaX) + Math.abs(deltaY) >= 8 && !isDockDropAt(mouseX, mouseY)) {
            DetachedChatManager.detach(tab, mouseX - 135, mouseY - 77);
        } else {
            ChatManager.getInstance().selectTab(tab);
        }
        return true;
    }

    public boolean isDockDropAt(int mouseX, int mouseY) {
        if (lastDrawScale <= 0.0F)
            return false;
        float localX = (mouseX - lastDrawX) / lastDrawScale;
        float localY = (mouseY - lastDrawY) / lastDrawScale;
        return localX >= 0.0F && localX < 48.0F * getDockedTabs().size() && localY >= 0.0F && localY < 16.0F;
    }

    private ChatMessage.Tab tabAt(int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!(mc.currentScreen instanceof GuiChat) || lastDrawScale <= 0.0F)
            return null;
        float localX = (mouseX - lastDrawX) / lastDrawScale;
        float localY = (mouseY - lastDrawY) / lastDrawScale;
        if (localY < 0.0F || localY >= 16.0F || localX < 0.0F)
            return null;
        int index = (int) (localX / 48.0F);
        List<ChatMessage.Tab> dockedTabs = getDockedTabs();
        if (index < 0 || index >= dockedTabs.size() || localX - index * 48.0F >= 46.0F)
            return null;
        return dockedTabs.get(index);
    }

    private List<ChatMessage.Tab> getDockedTabs() {
        List<ChatMessage.Tab> tabs = new ArrayList<ChatMessage.Tab>();
        for (ChatMessage.Tab tab : ChatMessage.Tab.values()) {
            if (tab == ChatMessage.Tab.ALL || !DetachedChatManager.isDetached(tab))
                tabs.add(tab);
        }
        return tabs;
    }

    private boolean isDmSelectorVisible() {
        ChatManager manager = ChatManager.getInstance();
        return manager.getInputTab() == ChatMessage.Tab.DM && !DetachedChatManager.isDetached(ChatMessage.Tab.DM);
    }

    private static String labelFor(ChatMessage.Tab tab) {
        switch (tab) {
        case ALL:
            return "All";
        case PARTY:
            return "Party";
        case GUILD:
            return "Guild";
        case DM:
            return "DM";
        default:
            throw new IllegalArgumentException("Unknown chat tab: " + tab);
        }
    }
}
