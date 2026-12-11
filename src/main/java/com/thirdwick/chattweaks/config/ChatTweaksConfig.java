package com.thirdwick.chattweaks.config;

import cc.polyfrost.oneconfig.config.Config;
import cc.polyfrost.oneconfig.config.annotations.Button;
import cc.polyfrost.oneconfig.config.annotations.Color;
import cc.polyfrost.oneconfig.config.annotations.Dropdown;
import cc.polyfrost.oneconfig.config.annotations.HUD;
import cc.polyfrost.oneconfig.config.annotations.Slider;
import cc.polyfrost.oneconfig.config.annotations.Switch;
import cc.polyfrost.oneconfig.config.annotations.Text;
import cc.polyfrost.oneconfig.config.data.Mod;
import cc.polyfrost.oneconfig.config.data.ModType;
import cc.polyfrost.oneconfig.config.core.OneColor;
import com.thirdwick.chattweaks.ChatTweaks;
import com.thirdwick.chattweaks.chat.ChatManager;
import com.thirdwick.chattweaks.ui.FilterListEditor;
import com.thirdwick.chattweaks.ui.ChatTabsHud;
import com.thirdwick.chattweaks.ui.JumpButtonHud;
import com.thirdwick.chattweaks.ui.PinnedMessageHud;
import com.thirdwick.chattweaks.ui.SearchHud;
import com.thirdwick.chattweaks.util.ChatExporter;
import net.minecraft.client.Minecraft;

public class ChatTweaksConfig extends Config {
    @Slider(name = "History lines", min = 100, max = 32000, step = 100, category = "History")
    public static int historyLimit = 1000;

    @Dropdown(name = "Duplicate detection", options = { "Consecutive only", "Time based",
            "Message history" }, category = "Duplicates")
    public static int duplicateMode = 0;

    @Slider(name = "Duplicate time window (seconds)", min = 1, max = 60, step = 1, category = "Duplicates")
    public static int duplicateTimeSeconds = 10;

    @Slider(name = "Duplicate history window (messages)", min = 1, max = 100, step = 1, category = "Duplicates")
    public static int duplicateHistorySize = 10;

    @Text(name = "Stored message filters", multiline = true, category = "Internal")
    public static String messageFilters = "";

    @Text(name = "Stored blocked players", multiline = true, category = "Internal")
    public static String blockedPlayers = "";

    @Slider(name = "Chat background opacity", min = 0, max = 100, step = 1, category = "Appearance")
    public static int backgroundOpacity = 50;

    @Slider(name = "Additional chat text scale (%)", min = 50, max = 150, step = 5, category = "Appearance")
    public static int additionalTextScale = 100;

    @Switch(name = "Show timestamps on hover", category = "Appearance")
    public static boolean hoverTimestamps = true;

    @Switch(name = "Show player heads", category = "Appearance")
    public static boolean playerHeads = true;

    @Text(name = "Translation target language", placeholder = "en", category = "Translation")
    public static String translationLanguage = "en";

    @Text(name = "Pinned message prefix", placeholder = "Pinned:", category = "Pinned message")
    public static String pinnedMessagePrefix = "Pinned:";

    @Dropdown(name = "Prefix color", options = { "Yellow", "Gold", "White", "Aqua", "Green", "Red",
            "Light purple" }, category = "Pinned message")
    public static int pinnedPrefixColor = 0;

    @Color(name = "Background color", allowAlpha = false, size = 1, category = "Pinned message")
    public static OneColor pinnedBackgroundColor = new OneColor(0, 0, 0);

    @Slider(name = "Background opacity (%)", min = 0, max = 100, step = 1, category = "Pinned message")
    public static int pinnedBackgroundOpacity = 80;

    @Slider(name = "Text scale (%)", min = 50, max = 200, step = 5, category = "Pinned message")
    public static int pinnedTextScale = 100;

    @Slider(name = "Wrap width", min = 160, max = 700, step = 10, category = "Pinned message")
    public static int pinnedWrapWidth = 360;

    @HUD(name = "Element styles", category = "Pinned message")
    public PinnedMessageHud pinnedMessage = new PinnedMessageHud();

    @HUD(name = "Chat tabs", category = "Chat")
    public ChatTabsHud chatTabs = new ChatTabsHud();

    @HUD(name = "Jump to bottom", category = "Chat")
    public JumpButtonHud jumpButton = new JumpButtonHud();

    @HUD(name = "Search controls", category = "Search")
    public SearchHud searchControls = new SearchHud();

    public ChatTweaksConfig() {
        super(new Mod(ChatTweaks.NAME, ModType.UTIL_QOL), "chattweaks.json");
        initialize();
        hideIf("Stored message filters", () -> true);
        hideIf("Stored blocked players", () -> true);
    }

    @Button(name = "Message regex filters", text = "Edit filters", category = "Filters")
    private void editMessageFilters() {
        openEditor(FilterListEditor.Type.MESSAGE_FILTERS);
    }

    @Button(name = "Blocked player names", text = "Edit players", category = "Filters")
    private void editBlockedPlayers() {
        openEditor(FilterListEditor.Type.BLOCKED_PLAYERS);
    }

    @Button(name = "Export chat history", text = "Export", category = "History")
    private void exportChat() {
        ChatExporter.export(Minecraft.getMinecraft(), ChatManager.getInstance().snapshot());
    }

    private void openEditor(FilterListEditor.Type type) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.displayGuiScreen(new FilterListEditor(mc.currentScreen, type));
    }
}
