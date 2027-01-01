package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.gui.chat.ChatGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = ChatGui.class, priority = 500)
public class ChatLinesMixin {
    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/chat/ChatGui;fill(IIIII)V"), index = 4)
    private int betterpolyplus$background(int color) {
        return GameStyle.chatBackground(color);
    }
}
