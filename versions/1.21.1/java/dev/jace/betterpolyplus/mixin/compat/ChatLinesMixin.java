package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ChatComponent.class)
public class ChatLinesMixin {
    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"), index = 4)
    private int betterpolyplus$background(int color) {
        return GameStyle.chatBackground(color);
    }
}
