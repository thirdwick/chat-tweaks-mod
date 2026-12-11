package com.thirdwick.chattweaks.ui;

import com.thirdwick.chattweaks.ChatTweaks;
import com.thirdwick.chattweaks.config.ChatTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class FilterListEditor extends GuiScreen {
    public enum Type {
        MESSAGE_FILTERS, BLOCKED_PLAYERS
    }

    private static final int ADD_BUTTON = -1;
    private static final int DONE_BUTTON = 0;
    private static final int REMOVE_BUTTON_BASE = 100;
    private static final int ROW_HEIGHT = 24;

    private final GuiScreen parent;
    private final Type type;
    private final List<String> entries = new ArrayList<String>();
    private final List<GuiTextField> fields = new ArrayList<GuiTextField>();
    private int firstVisible;
    private int focusedRow = -1;
    private int visibleRows;

    public FilterListEditor(GuiScreen parent, Type type) {
        this.parent = parent;
        this.type = type;
        String source = type == Type.MESSAGE_FILTERS ? ChatTweaksConfig.messageFilters
                : ChatTweaksConfig.blockedPlayers;
        if (source != null && !source.isEmpty()) {
            for (String line : source.split("\\r?\\n", -1))
                entries.add(line);
            while (!entries.isEmpty() && entries.get(entries.size() - 1).isEmpty()) {
                entries.remove(entries.size() - 1);
            }
        }
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        buttonList.clear();
        fields.clear();
        visibleRows = Math.max(1, Math.min(12, (height - 122) / ROW_HEIGHT));
        firstVisible = Math.max(0, Math.min(firstVisible, Math.max(0, entries.size() - visibleRows)));

        for (int visibleIndex = 0; visibleIndex < visibleRows; visibleIndex++) {
            int entryIndex = firstVisible + visibleIndex;
            if (entryIndex >= entries.size())
                break;
            int rowY = 54 + visibleIndex * ROW_HEIGHT;
            GuiTextField field = new GuiTextField(entryIndex, fontRendererObj, 20, rowY, width - 72, 20);
            field.setMaxStringLength(type == Type.MESSAGE_FILTERS ? 512 : 16);
            field.setText(entries.get(entryIndex));
            field.setFocused(entryIndex == focusedRow);
            fields.add(field);
            buttonList.add(new GuiButton(REMOVE_BUTTON_BASE + entryIndex, width - 44, rowY, 24, 20, "X"));
        }

        buttonList.add(new GuiButton(ADD_BUTTON, 20, height - 34, 88, 20, "Add line"));
        buttonList.add(new GuiButton(DONE_BUTTON, width - 90, height - 34, 70, 20, "Done"));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        commitVisibleFields();
        if (button.id == DONE_BUTTON) {
            saveAndClose();
        } else if (button.id == ADD_BUTTON) {
            entries.add("");
            focusedRow = entries.size() - 1;
            if (focusedRow >= firstVisible + visibleRows)
                firstVisible = focusedRow - visibleRows + 1;
            initGui();
        } else if (button.id >= REMOVE_BUTTON_BASE) {
            int row = button.id - REMOVE_BUTTON_BASE;
            if (row >= 0 && row < entries.size()) {
                entries.remove(row);
                if (focusedRow == row)
                    focusedRow = -1;
                else if (focusedRow > row)
                    focusedRow--;
                initGui();
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            commitVisibleFields();
            saveAndClose();
            return;
        }
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            commitVisibleFields();
            entries.add("");
            focusedRow = entries.size() - 1;
            if (focusedRow >= firstVisible + visibleRows)
                firstVisible = focusedRow - visibleRows + 1;
            initGui();
            return;
        }

        boolean handled = false;
        for (int i = 0; i < fields.size(); i++) {
            GuiTextField field = fields.get(i);
            if (field.isFocused()) {
                field.textboxKeyTyped(typedChar, keyCode);
                focusedRow = firstVisible + i;
                handled = true;
                break;
            }
        }
        if (!handled)
            super.keyTyped(typedChar, keyCode);
        commitVisibleFields();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        focusedRow = -1;
        for (int i = 0; i < fields.size(); i++) {
            GuiTextField field = fields.get(i);
            field.mouseClicked(mouseX, mouseY, mouseButton);
            if (field.isFocused())
                focusedRow = firstVisible + i;
        }
        commitVisibleFields();
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0)
            return;
        commitVisibleFields();
        int maxFirst = Math.max(0, entries.size() - visibleRows);
        firstVisible = Math.max(0, Math.min(maxFirst, firstVisible + (wheel < 0 ? 1 : -1)));
        initGui();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        String title = type == Type.MESSAGE_FILTERS ? "Message regex filters" : "Blocked player names";
        drawCenteredString(fontRendererObj, title, width / 2, 20, 0xFFFFFF);
        String instructions = type == Type.MESSAGE_FILTERS ? "One regex per row. Press Enter to add another row."
                : "One player name per row. Press Enter to add another row.";
        drawCenteredString(fontRendererObj, instructions, width / 2, 36, 0xAAAAAA);
        for (GuiTextField field : fields)
            field.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private void commitVisibleFields() {
        for (int i = 0; i < fields.size(); i++) {
            int entryIndex = firstVisible + i;
            if (entryIndex < entries.size())
                entries.set(entryIndex, fields.get(i).getText());
        }
    }

    private void saveAndClose() {
        commitVisibleFields();
        String value = String.join("\n", entries);
        if (type == Type.MESSAGE_FILTERS)
            ChatTweaksConfig.messageFilters = value;
        else
            ChatTweaksConfig.blockedPlayers = value;
        ChatTweaks.config.save();
        Minecraft.getMinecraft().displayGuiScreen(parent);
    }
}
