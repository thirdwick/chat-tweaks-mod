package com.thirdwick.chattweaks.mixin;

import com.thirdwick.chattweaks.chat.ChatManager;
import com.thirdwick.chattweaks.chat.ChatMessage;
import com.thirdwick.chattweaks.config.ChatTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@SideOnly(Side.CLIENT)
@Mixin(GuiNewChat.class)
public abstract class GuiNewChatMixin {
    @Shadow
    @Final
    private List<ChatLine> drawnChatLines;
    @Unique
    private List<ChatLine> chattweaks$beforeDrawLines;
    @Unique
    private ChatMessage chattweaks$lineMessage;
    @Unique
    private boolean chattweaks$drawMatrixPushed;

    @Inject(method = "printChatMessage", at = @At("HEAD"), cancellable = true)
    private void chattweaks$filterIncoming(IChatComponent component, CallbackInfo callback) {
        if (ChatManager.getInstance().interceptIncoming(component))
            callback.cancel();
    }

    @Inject(method = "printChatMessage", at = @At("RETURN"))
    private void chattweaks$finishIncoming(IChatComponent component, CallbackInfo callback) {
        ChatManager.getInstance().finishIncoming();
    }

    @ModifyArg(method = "printChatMessage", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiNewChat;printChatMessageWithOptionalDeletion(Lnet/minecraft/util/IChatComponent;I)V"), index = 1)
    private int chattweaks$trackMessageId(int vanillaId) {
        ChatManager manager = ChatManager.getInstance();
        return manager.getPendingMessage() == null ? vanillaId
                : (int) (0x40000000L + manager.getPendingMessage().getId());
    }

    @Inject(method = "setChatLine", at = @At("HEAD"))
    private void chattweaks$captureLines(IChatComponent component, int chatLineId, int updateCounter,
            boolean displayOnly, CallbackInfo callback) {
        ChatManager manager = ChatManager.getInstance();
        chattweaks$lineMessage = manager.getPendingMessage();
        if (chattweaks$lineMessage == null)
            chattweaks$lineMessage = manager.messageForVanillaId(chatLineId);
        if (chattweaks$lineMessage != null) {
            chattweaks$beforeDrawLines = new ArrayList<ChatLine>(drawnChatLines);
        } else {
            chattweaks$beforeDrawLines = null;
        }
    }

    @Inject(method = "setChatLine", at = @At("RETURN"))
    private void chattweaks$associateLines(IChatComponent component, int chatLineId, int updateCounter,
            boolean displayOnly, CallbackInfo callback) {
        if (chattweaks$beforeDrawLines != null) {
            ChatManager.getInstance().bindNewLines(chattweaks$beforeDrawLines, drawnChatLines, chattweaks$lineMessage);
            chattweaks$beforeDrawLines = null;
        }
        chattweaks$lineMessage = null;
    }

    @Inject(method = "deleteChatLine", at = @At("HEAD"))
    private void chattweaks$removeOldLineMappings(int chatLineId, CallbackInfo callback) {
        ChatManager.getInstance().removeLinesForVanillaId(chatLineId);
    }

    @Inject(method = "clearChatMessages", at = @At("TAIL"))
    private void chattweaks$clearTrackedHistory(CallbackInfo callback) {
        ChatManager.getInstance().clear();
    }

    @ModifyConstant(method = "setChatLine", constant = @org.spongepowered.asm.mixin.injection.Constant(intValue = 100))
    private int chattweaks$historyLimit(int vanillaLimit) {
        return Math.max(100, Math.min(32000, ChatTweaksConfig.historyLimit));
    }

    @ModifyArg(method = "drawChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;drawRect(IIIII)V", ordinal = 0), index = 4)
    private int chattweaks$backgroundOpacity(int color) {
        int alpha = Math.max(0, Math.min(100, ChatTweaksConfig.backgroundOpacity)) * 255 / 100;
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    @Inject(method = "drawChat", at = @At("HEAD"))
    private void chattweaks$filterRenderedLines(int updateCounter, CallbackInfo callback) {
        chattweaks$beforeDrawLines = new ArrayList<ChatLine>(drawnChatLines);
        List<ChatLine> visible = new ArrayList<ChatLine>();
        ChatManager manager = ChatManager.getInstance();
        for (ChatLine line : drawnChatLines) {
            if (manager.isVisible(line))
                visible.add(line);
        }
        drawnChatLines.clear();
        drawnChatLines.addAll(visible);

        float scale = Math.max(0.5F, Math.min(1.5F, ChatTweaksConfig.additionalTextScale / 100.0F));
        if (scale != 1.0F || ChatTweaksConfig.playerHeads) {
            GL11.glPushMatrix();
            if (scale != 1.0F)
                GL11.glScalef(scale, scale, 1.0F);
            if (ChatTweaksConfig.playerHeads) {
                GL11.glTranslatef(8.0F * Minecraft.getMinecraft().gameSettings.chatScale, 0.0F, 0.0F);
            }
            chattweaks$drawMatrixPushed = true;
        }
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "getChatComponent", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int chattweaks$adjustComponentHitX(int mouseX) {
        if (!ChatTweaksConfig.playerHeads)
            return mouseX;
        Minecraft mc = Minecraft.getMinecraft();
        int scaleFactor = new ScaledResolution(mc).getScaleFactor();
        float additionalScale = Math.max(0.5F, Math.min(1.5F, ChatTweaksConfig.additionalTextScale / 100.0F));
        return mouseX - Math.round(8.0F * mc.gameSettings.chatScale * additionalScale * scaleFactor);
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "getChatComponent", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int chattweaks$adjustComponentHitY(int mouseY) {
        float additionalScale = Math.max(0.5F, Math.min(1.5F, ChatTweaksConfig.additionalTextScale / 100.0F));
        return Math.round(mouseY / additionalScale);
    }

    @Inject(method = "drawChat", at = @At("RETURN"))
    private void chattweaks$restoreRenderedLines(int updateCounter, CallbackInfo callback) {
        if (ChatTweaksConfig.playerHeads)
            chattweaks$drawPlayerHeads(updateCounter);
        if (chattweaks$beforeDrawLines != null) {
            drawnChatLines.clear();
            drawnChatLines.addAll(chattweaks$beforeDrawLines);
            chattweaks$beforeDrawLines = null;
        }
        if (chattweaks$drawMatrixPushed) {
            GL11.glPopMatrix();
            chattweaks$drawMatrixPushed = false;
        }
    }

    @Unique
    private void chattweaks$drawPlayerHeads(int updateCounter) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.getNetHandler() == null || mc.gameSettings.chatVisibility == EntityPlayer.EnumChatVisibility.HIDDEN)
            return;

        GuiNewChat chat = (GuiNewChat) (Object) this;
        int scroll = ((GuiNewChatAccessor) (Object) this).chattweaks$getScrollPos();
        int lastVisible = Math.min(drawnChatLines.size(), scroll + chat.getLineCount());
        int index = Math.min(scroll, drawnChatLines.size());
        boolean chatOpen = mc.currentScreen instanceof GuiChat;
        float opacity = mc.gameSettings.chatOpacity * 0.9F + 0.1F;
        ChatManager manager = ChatManager.getInstance();
        Map<String, NetworkPlayerInfo> playersByName = new HashMap<String, NetworkPlayerInfo>();
        Set<String> playerNames = new HashSet<String>();
        for (NetworkPlayerInfo info : mc.getNetHandler().getPlayerInfoMap()) {
            String name = info.getGameProfile().getName();
            if (name != null) {
                String normalizedName = name.toLowerCase(Locale.ROOT);
                playersByName.put(normalizedName, info);
                playerNames.add(normalizedName);
            }
        }

        while (index < lastVisible) {
            ChatMessage message = manager.messageFor(drawnChatLines.get(index));
            int groupEnd = index;
            while (groupEnd + 1 < lastVisible && manager.messageFor(drawnChatLines.get(groupEnd + 1)) == message) {
                groupEnd++;
            }
            if (message != null) {
                String senderName = ChatManager.findFirstTabPlayerName(message.getPlainText(), playerNames);
                NetworkPlayerInfo info = senderName == null ? null
                        : playersByName.get(senderName.toLowerCase(Locale.ROOT));
                ChatLine firstMessageLine = drawnChatLines.get(groupEnd);
                float brightness = chatOpen ? 1.0F
                        : chattweaks$getLineBrightness(updateCounter - firstMessageLine.getUpdatedCounter());
                float alpha = brightness * opacity;
                if (info != null && alpha * 255.0F > 3.0F) {
                    chattweaks$drawHead(info, groupEnd - scroll, alpha);
                }
            }
            index = groupEnd + 1;
        }
    }

    @Unique
    private float chattweaks$getLineBrightness(int age) {
        float fade = Math.max(0.0F, Math.min(1.0F, (1.0F - age / 200.0F) * 10.0F));
        return fade * fade;
    }

    @Unique
    private void chattweaks$drawHead(NetworkPlayerInfo info, int lineIndex, float alpha) {
        Minecraft mc = Minecraft.getMinecraft();
        float chatScale = mc.gameSettings.chatScale;
        GL11.glPushMatrix();
        GL11.glTranslatef(-8.0F * chatScale, 0.0F, 0.0F);
        GL11.glTranslatef(2.0F, 20.0F, 0.0F);
        GL11.glScalef(chatScale, chatScale, 1.0F);
        GL11.glTranslatef(0.0F, -lineIndex * 9.0F - 8.0F, 0.0F);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, alpha);
        mc.getTextureManager().bindTexture(info.getLocationSkin());
        Gui.drawScaledCustomSizeModalRect(0, 0, 8, 8, 8, 8, 8, 8, 64.0F, 64.0F);
        Gui.drawScaledCustomSizeModalRect(0, 0, 40, 8, 8, 8, 8, 8, 64.0F, 64.0F);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }
}
