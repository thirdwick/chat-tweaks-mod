package com.thirdwick.chattweaks.chat;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;

public class ChatManagerTest {
    @Test
    public void classifiesHypixelChatPrefixes() {
        assertEquals(ChatMessage.Tab.PARTY, ChatManager.classify("Party > Tarot: hello"));
        assertEquals(ChatMessage.Tab.GUILD, ChatManager.classify("Guild > Tarot: hello"));
        assertEquals(ChatMessage.Tab.GUILD, ChatManager.classify("Officer > Tarot: hello"));
        assertEquals(ChatMessage.Tab.DM, ChatManager.classify("From Tarot: hello"));
        assertEquals(ChatMessage.Tab.DM, ChatManager.classify("To Tarot: hello"));
        assertEquals(ChatMessage.Tab.ALL, ChatManager.classify("Welcome to the lobby"));
    }

    @Test
    public void extractsSendersWithAndWithoutRanks() {
        assertEquals("Tarot", ChatManager.findSender("[MVP+] Tarot: hello"));
        assertEquals("Tarot", ChatManager.findSender("Tarot: hello"));
        assertEquals("Nightmareeeee", ChatManager.findSender("Veteran [MVP+] Nightmareeeee: hello"));
        assertEquals("Tarot", ChatManager.findSender("[11] [MVP+] Tarot: hello"));
        assertEquals("Tarot", ChatManager.findSender("  [11] [MVP+] Tarot: hello  "));
        assertEquals(null, ChatManager.findSender("Guild > Tarot: hello"));
    }

    @Test
    public void stripsMinecraftFormattingCodes() {
        assertEquals("Hello!", ChatManager.stripFormatting("\u00a7aHello\u00a7l!"));
    }

    @Test
    public void findsFirstTabPlayerNameInFormattedMessageHeader() {
        Set<String> tabNames = new HashSet<String>(Arrays.asList("alpha", "bravo"));
        assertEquals("Alpha",
                ChatManager.findFirstTabPlayerName("\u00a7a[VIP] Alpha \u00a7b[MVP+] Bravo: hello", tabNames));
        assertEquals(null, ChatManager.findFirstTabPlayerName("System message: Alpha joined", tabNames));
    }

    @Test
    public void extractsDirectMessageContactsWithOptionalRanks() {
        assertEquals("Tarot", ChatManager.findDmContact("From [MVP+] Tarot: hello"));
        assertEquals("Player_1", ChatManager.findDmContact("To Player_1: hello"));
        assertEquals(null, ChatManager.findDmContact("Party > Tarot: hello"));
    }

    @Test
    public void routesMessagesToTheSelectedChannelWithoutRewritingCommands() {
        assertEquals("/pc hello", ChatChannelRouter.route("hello", ChatMessage.Tab.PARTY, null));
        assertEquals("/gc hello", ChatChannelRouter.route("hello", ChatMessage.Tab.GUILD, null));
        assertEquals("/msg Tarot hello", ChatChannelRouter.route("hello", ChatMessage.Tab.DM, "Tarot"));
        assertEquals(null, ChatChannelRouter.route("hello", ChatMessage.Tab.DM, null));
        assertEquals("/warp home", ChatChannelRouter.route("/warp home", ChatMessage.Tab.PARTY, null));
        assertEquals("hello", ChatChannelRouter.route("hello", ChatMessage.Tab.ALL, null));
    }
}
