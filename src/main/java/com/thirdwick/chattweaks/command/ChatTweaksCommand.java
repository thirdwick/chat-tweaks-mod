package com.thirdwick.chattweaks.command;

import com.thirdwick.chattweaks.chat.ChatManager;
import com.thirdwick.chattweaks.util.ChatExporter;
import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.BlockPos;

import java.util.Collections;
import java.util.List;

public final class ChatTweaksCommand extends CommandBase {
    @Override
    public String getCommandName() {
        return "chattweaks";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/chattweaks export";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) throws CommandException {
        if (arguments.length == 1 && "export".equalsIgnoreCase(arguments[0])) {
            ChatExporter.export(Minecraft.getMinecraft(), ChatManager.getInstance().snapshot());
            return;
        }
        ChatManager.getInstance().addLocal("\u00a77Usage: /chattweaks export");
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] arguments, BlockPos position) {
        return arguments.length == 1 ? Collections.singletonList("export") : Collections.<String>emptyList();
    }
}
