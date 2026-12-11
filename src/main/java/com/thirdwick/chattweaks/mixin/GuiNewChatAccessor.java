package com.thirdwick.chattweaks.mixin;

import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiNewChat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(GuiNewChat.class)
public interface GuiNewChatAccessor {
    @Accessor("drawnChatLines")
    List<ChatLine> chattweaks$getDrawnChatLines();

    @Accessor("scrollPos")
    int chattweaks$getScrollPos();

    @Accessor("scrollPos")
    void chattweaks$setScrollPos(int scrollPos);
}
