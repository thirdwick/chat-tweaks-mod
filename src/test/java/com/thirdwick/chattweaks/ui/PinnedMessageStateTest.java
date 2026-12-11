package com.thirdwick.chattweaks.ui;

import com.thirdwick.chattweaks.chat.ChatMessage;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PinnedMessageStateTest {
    @Test
    public void pinRetainsFormattedMessageAndTogglesOff() {
        ChatComponentText component = new ChatComponentText("Styled message");
        component.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.AQUA).setBold(true));
        ChatMessage message = new ChatMessage(1L, 1L, component, "Styled message", null, ChatMessage.Tab.ALL, false);

        PinnedMessageState.toggle(message);

        assertEquals(component.getFormattedText(), PinnedMessageState.getFormattedMessage());
        assertTrue(PinnedMessageState.isPinned(message));

        PinnedMessageState.toggle(message);

        assertFalse(PinnedMessageState.isPinned(message));
        assertNull(PinnedMessageState.getFormattedMessage());
    }
}
