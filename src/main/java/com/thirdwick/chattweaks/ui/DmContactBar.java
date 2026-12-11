package com.thirdwick.chattweaks.ui;

import com.thirdwick.chattweaks.chat.ChatManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;

import java.util.ArrayList;
import java.util.List;

public final class DmContactBar {
    public static final int HEIGHT = 20;
    public static final int WIDTH = 270;
    private static final int NAV_WIDTH = 14;
    private static final int CONTACT_GAP = 2;

    private DmContactBar() {
    }

    public static Layout createLayout(int x, int y, int width, int height, List<String> contacts, int firstContact) {
        int first = Math.max(0, Math.min(firstContact, Math.max(0, contacts.size() - 1)));
        int labelWidth = 28;
        int previousX = x + labelWidth;
        int contactsX = previousX + NAV_WIDTH + CONTACT_GAP;
        int nextX = x + width - NAV_WIDTH - 3;
        int contactRight = nextX - CONTACT_GAP;
        FontRenderer font = Minecraft.getMinecraft().fontRendererObj;
        List<ContactButton> buttons = new ArrayList<ContactButton>();
        int buttonX = contactsX;
        for (int i = first; i < contacts.size(); i++) {
            int buttonWidth = font.getStringWidth(contacts.get(i)) + 8;
            if (buttonX + buttonWidth > contactRight)
                break;
            buttons.add(new ContactButton(contacts.get(i), buttonX, buttonWidth));
            buttonX += buttonWidth + CONTACT_GAP;
        }
        return new Layout(x, y, width, height, contacts, first, previousX, contactsX, nextX, buttons);
    }

    public static void draw(Layout layout, String selectedContact) {
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRendererObj;
        Gui.drawRect(layout.x, layout.y, layout.x + layout.width, layout.y + layout.height, 0xCC111111);
        font.drawStringWithShadow("To:", layout.x + 4, layout.y + (layout.height - 8) / 2, 0xFFCCCCCC);

        drawNavigation(font, layout.previousX, layout.y, layout, true);
        drawNavigation(font, layout.nextX, layout.y, layout, false);
        if (layout.contacts.isEmpty()) {
            font.drawStringWithShadow("No DM history", layout.contactsX + 3, layout.y + (layout.height - 8) / 2,
                    0xFFCCCCCC);
            return;
        }
        for (ContactButton button : layout.buttons) {
            boolean selected = button.contact.equalsIgnoreCase(selectedContact);
            Gui.drawRect(button.x, layout.y + 2, button.x + button.width, layout.y + layout.height - 2,
                    selected ? 0xCC345B7E : 0xAA292929);
            font.drawStringWithShadow(button.contact, button.x + 4, layout.y + (layout.height - 8) / 2,
                    selected ? 0xFFFFFFFF : 0xFFCCCCCC);
        }
    }

    public static Hit hitAt(Layout layout, int mouseX, int mouseY) {
        if (mouseX < layout.x || mouseX >= layout.x + layout.width || mouseY < layout.y
                || mouseY >= layout.y + layout.height)
            return null;
        if (!layout.contacts.isEmpty() && mouseX >= layout.previousX && mouseX < layout.previousX + NAV_WIDTH
                && layout.firstContact > 0) {
            return new Hit(null, layout.firstContact - 1);
        }
        if (!layout.contacts.isEmpty() && mouseX >= layout.nextX && mouseX < layout.nextX + NAV_WIDTH
                && layout.firstContact < layout.contacts.size() - 1) {
            return new Hit(null, layout.firstContact + 1);
        }
        for (ContactButton button : layout.buttons) {
            if (mouseX >= button.x && mouseX < button.x + button.width) {
                return new Hit(button.contact, layout.firstContact);
            }
        }
        return new Hit(null, layout.firstContact);
    }

    private static void drawNavigation(FontRenderer font, int x, int y, Layout layout, boolean previous) {
        int maxIndex = layout.contacts.size() - 1;
        boolean enabled = previous ? layout.firstContact > 0 : layout.firstContact < maxIndex;
        Gui.drawRect(x, y + 2, x + NAV_WIDTH, y + layout.height - 2, enabled ? 0xAA292929 : 0x66333333);
        font.drawStringWithShadow(previous ? "<" : ">", x + 4, y + (layout.height - 8) / 2,
                enabled ? 0xFFFFFFFF : 0xFF777777);
    }

    public static final class Layout {
        private final int x;
        private final int y;
        private final int width;
        private final int height;
        private final List<String> contacts;
        private final int firstContact;
        private final int previousX;
        private final int contactsX;
        private final int nextX;
        private final List<ContactButton> buttons;

        private Layout(int x, int y, int width, int height, List<String> contacts, int firstContact, int previousX,
                int contactsX, int nextX, List<ContactButton> buttons) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.contacts = contacts;
            this.firstContact = firstContact;
            this.previousX = previousX;
            this.contactsX = contactsX;
            this.nextX = nextX;
            this.buttons = buttons;
        }

        public int getFirstContact() {
            return firstContact;
        }
    }

    public static final class Hit {
        private final String contact;
        private final int firstContact;

        private Hit(String contact, int firstContact) {
            this.contact = contact;
            this.firstContact = firstContact;
        }

        public String getContact() {
            return contact;
        }

        public int getFirstContact() {
            return firstContact;
        }
    }

    private static final class ContactButton {
        private final String contact;
        private final int x;
        private final int width;

        private ContactButton(String contact, int x, int width) {
            this.contact = contact;
            this.x = x;
            this.width = width;
        }
    }
}
