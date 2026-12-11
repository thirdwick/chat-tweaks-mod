package com.thirdwick.chattweaks;

import com.thirdwick.chattweaks.command.ChatTweaksCommand;
import com.thirdwick.chattweaks.config.ChatTweaksConfig;
import com.thirdwick.chattweaks.ui.ChatOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;

@Mod(modid = ChatTweaks.MOD_ID, name = ChatTweaks.NAME, version = ChatTweaks.VERSION)
public final class ChatTweaks {
    public static final String MOD_ID = "chattweaks";
    public static final String NAME = "Chat Tweaks";
    public static final String VERSION = "1.0.0";

    @Mod.Instance(MOD_ID)
    public static ChatTweaks INSTANCE;

    public static ChatTweaksConfig config;

    @Mod.EventHandler
    public void onInitialize(FMLInitializationEvent event) {
        config = new ChatTweaksConfig();
        MinecraftForge.EVENT_BUS.register(new ChatOverlay());
        net.minecraftforge.client.ClientCommandHandler.instance.registerCommand(new ChatTweaksCommand());
    }
}
