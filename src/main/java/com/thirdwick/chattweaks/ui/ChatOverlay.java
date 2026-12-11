package com.thirdwick.chattweaks.ui;

import com.thirdwick.chattweaks.chat.ChatHitTester;
import com.thirdwick.chattweaks.chat.ChatManager;
import com.thirdwick.chattweaks.chat.ChatMessage;
import com.thirdwick.chattweaks.config.ChatTweaksConfig;
import com.thirdwick.chattweaks.util.Translator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class ChatOverlay {
    private static final String[] MENU_ITEMS = { "Copy message", "Copy line", "Translate message", "Hide message" };
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);
    private ChatHitTester.Hit menuHit;
    private int menuX;
    private int menuY;

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL)
            return;
        Minecraft mc = Minecraft.getMinecraft();
        DetachedChatManager.render();
        if (mc.currentScreen instanceof GuiChat) {
            drawContextMenu();
            drawHoverInfo(event.resolution);
        }
    }

    @SubscribeEvent
    public void onGlobalMouseInput(MouseEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null && !(mc.currentScreen instanceof GuiChat))
            return;
        ScaledResolution resolution = new ScaledResolution(mc);
        int mouseX = event.x * resolution.getScaledWidth() / mc.displayWidth;
        int mouseY = resolution.getScaledHeight() - event.y * resolution.getScaledHeight() / mc.displayHeight - 1;

        if (event.dwheel != 0 && DetachedChatManager.scrollAt(mouseX, mouseY, event.dwheel)) {
            event.setCanceled(true);
            return;
        }
        if (event.button == 0 && event.buttonstate) {
            if (DetachedChatManager.beginMouseInteraction(mouseX, mouseY)) {
                if (mc.currentScreen == null)
                    mc.displayGuiScreen(new GuiChat());
                event.setCanceled(true);
            }
        } else if (event.button == 0 && !event.buttonstate
                && DetachedChatManager.finishMouseInteraction(mouseX, mouseY, ChatTweaksConfigHolder.tabs())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onMouseInput(GuiScreenEvent.MouseInputEvent.Pre event) {
        if (!(event.gui instanceof GuiChat))
            return;
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution resolution = new ScaledResolution(mc);
        int mouseX = Mouse.getX() * resolution.getScaledWidth() / mc.displayWidth;
        int mouseY = resolution.getScaledHeight() - Mouse.getY() * resolution.getScaledHeight() / mc.displayHeight - 1;
        int button = Mouse.getEventButton();
        int wheel = Mouse.getEventDWheel();

        if (menuHit != null) {
            if (Mouse.getEventButtonState())
                handleMenuClick(mouseX, mouseY, event);
            return;
        }
        if (button == -1 && wheel != 0 && DetachedChatManager.scrollAt(mouseX, mouseY, wheel)) {
            event.setCanceled(true);
            return;
        }

        if (button == 0 && Mouse.getEventButtonState()) {
            if (DetachedChatManager.beginMouseInteraction(mouseX, mouseY)
                    || ChatTweaksConfigHolder.tabs().handleDmContactInputAt(mouseX, mouseY)
                    || ChatTweaksConfigHolder.tabs().beginMouseInteraction(mouseX, mouseY)
                    || ChatTweaksConfigHolder.jump().jumpAt(mouseX, mouseY)) {
                event.setCanceled(true);
                return;
            }
            int searchHit = ChatTweaksConfigHolder.search().hitAt(mouseX, mouseY);
            if (searchHit >= 0) {
                if (searchHit == 0)
                    SearchState.setFocused(true);
                else {
                    SearchState.toggleRegex();
                    SearchState.setFocused(false);
                }
                event.setCanceled(true);
                return;
            }
        }

        if (button == 0 && !Mouse.getEventButtonState()) {
            if (DetachedChatManager.finishMouseInteraction(mouseX, mouseY, ChatTweaksConfigHolder.tabs())
                    || ChatTweaksConfigHolder.tabs().finishMouseInteraction(mouseX, mouseY)) {
                event.setCanceled(true);
                return;
            }
        }

        if (!Mouse.getEventButtonState())
            return;
        if (button == 1) {
            ChatHitTester.Hit hit = ChatHitTester.hitTest(mouseX, mouseY);
            if (hit != null && hit.getMessage() != null) {
                menuHit = hit;
                menuX = Math.min(mouseX, resolution.getScaledWidth() - 132);
                menuY = Math.min(mouseY, resolution.getScaledHeight() - 90);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onKeyboardInput(GuiScreenEvent.KeyboardInputEvent.Pre event) {
        if (!(event.gui instanceof GuiChat) || !Keyboard.getEventKeyState())
            return;
        int key = Keyboard.getEventKey();
        boolean control = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);

        if (control && key == Keyboard.KEY_F) {
            ChatManager.getInstance().selectDisplayTab(ChatMessage.Tab.ALL);
            SearchState.open();
            event.setCanceled(true);
            return;
        }
        if (!SearchState.isOpen())
            return;
        if (key == Keyboard.KEY_ESCAPE) {
            SearchState.close();
            event.setCanceled(true);
            return;
        }
        if (!SearchState.isFocused())
            return;

        String text = SearchState.getText();
        if (key == Keyboard.KEY_BACK) {
            if (!text.isEmpty())
                text = text.substring(0, text.length() - 1);
        } else if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
            SearchState.setFocused(false);
        } else {
            char character = Keyboard.getEventCharacter();
            if (character >= 32 && character != 127 && text.length() < 128)
                text += character;
        }
        SearchState.setText(text);
        event.setCanceled(true);
    }

    private void drawContextMenu() {
        if (menuHit == null)
            return;
        int itemCount = MENU_ITEMS.length + 1;
        Gui.drawRect(menuX, menuY, menuX + 132, menuY + itemCount * 18, 0xEE101010);
        Gui.drawRect(menuX, menuY, menuX + 132, menuY + 1, 0xFF8A8A8A);
        Minecraft mc = Minecraft.getMinecraft();
        for (int i = 0; i < MENU_ITEMS.length; i++) {
            mc.fontRendererObj.drawStringWithShadow(MENU_ITEMS[i], menuX + 6, menuY + 5 + i * 18, 0xFFFFFF);
        }
        String pinLabel = menuHit.getMessage() != null && PinnedMessageState.isPinned(menuHit.getMessage())
                ? "Unpin message"
                : "Pin message";
        mc.fontRendererObj.drawStringWithShadow(pinLabel, menuX + 6, menuY + 5 + MENU_ITEMS.length * 18, 0xFFFFFF);
    }

    private void handleMenuClick(int mouseX, int mouseY, GuiScreenEvent.MouseInputEvent.Pre event) {
        if (Mouse.getEventButton() != 0) {
            closeMenu();
            event.setCanceled(true);
            return;
        }
        int row = (mouseY - menuY) / 18;
        if (mouseX >= menuX && mouseX <= menuX + 132 && row >= 0 && row < MENU_ITEMS.length + 1) {
            ChatMessage message = menuHit.getMessage();
            if (row == 0)
                copy(ChatManager.stripFormatting(message.getPlainText()));
            else if (row == 1)
                copy(ChatManager.stripFormatting(menuHit.getWrappedText()));
            else if (row == 2) {
                Translator.translate(ChatManager.stripFormatting(message.getPlainText()),
                        ChatTweaksConfig.translationLanguage);
                closeMenu();
            } else if (row == 3) {
                ChatManager.getInstance().hide(message);
                closeMenu();
            } else if (row == MENU_ITEMS.length) {
                PinnedMessageState.toggle(message);
                closeMenu();
            }
            event.setCanceled(true);
            return;
        }
        closeMenu();
        event.setCanceled(true);
    }

    private void copy(String text) {
        GuiScreen.setClipboardString(text);
        ChatManager.getInstance().addLocal("\u00a77Copied");
        closeMenu();
    }

    private void closeMenu() {
        menuHit = null;
    }

    private void drawHoverInfo(ScaledResolution resolution) {
        Minecraft mc = Minecraft.getMinecraft();
        int mouseX = Mouse.getX() * resolution.getScaledWidth() / mc.displayWidth;
        int mouseY = resolution.getScaledHeight() - Mouse.getY() * resolution.getScaledHeight() / mc.displayHeight - 1;
        ChatHitTester.Hit hit = ChatHitTester.hitTest(mouseX, mouseY);
        if (hit == null || hit.getMessage() == null)
            return;

        if (ChatTweaksConfig.hoverTimestamps) {
            String time = timeFormat.format(new Date(hit.getMessage().getReceivedAt()));
            int tooltipX = Math.min(mouseX + 8, resolution.getScaledWidth() - 70);
            int tooltipY = Math.max(2, mouseY - 18);
            Gui.drawRect(tooltipX, tooltipY, tooltipX + 64, tooltipY + 14, 0xDD111111);
            mc.fontRendererObj.drawStringWithShadow(time, tooltipX + 4, tooltipY + 3, 0xDDDDDD);
        }
    }

    private static final class ChatTweaksConfigHolder {
        private static ChatTabsHud tabs() {
            return com.thirdwick.chattweaks.ChatTweaks.config.chatTabs;
        }

        private static JumpButtonHud jump() {
            return com.thirdwick.chattweaks.ChatTweaks.config.jumpButton;
        }

        private static SearchHud search() {
            return com.thirdwick.chattweaks.ChatTweaks.config.searchControls;
        }
    }
}
