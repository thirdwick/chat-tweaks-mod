package com.thirdwick.chattweaks.mixin;

import com.thirdwick.chattweaks.chat.ChatChannelRouter;
import com.thirdwick.chattweaks.chat.ChatManager;
import com.thirdwick.chattweaks.chat.ChatMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiScreen.class)
public abstract class GuiScreenMixin {
    @Inject(method = "sendChatMessage(Ljava/lang/String;Z)V", at = @At("HEAD"), cancellable = true)
    private void chattweaks$requireDmRecipient(String message, boolean addToChat, CallbackInfo callback) {
        if (!(Minecraft.getMinecraft().currentScreen instanceof GuiChat) || message == null || message.isEmpty()
                || message.charAt(0) == '/')
            return;
        ChatManager manager = ChatManager.getInstance();
        if (manager.getInputTab() == ChatMessage.Tab.DM && manager.getSelectedDmContact() == null) {
            manager.addLocal("\u00a7cSelect a DM contact before sending.");
            callback.cancel();
        }
    }

    @ModifyVariable(method = "sendChatMessage(Ljava/lang/String;Z)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private String chattweaks$routeMessage(String message) {
        if (!(Minecraft.getMinecraft().currentScreen instanceof GuiChat))
            return message;
        ChatManager manager = ChatManager.getInstance();
        ChatMessage.Tab tab = manager.getInputTab();
        String routed = ChatChannelRouter.route(message, tab, manager.getSelectedDmContact());
        return routed == null ? message : routed;
    }
}
