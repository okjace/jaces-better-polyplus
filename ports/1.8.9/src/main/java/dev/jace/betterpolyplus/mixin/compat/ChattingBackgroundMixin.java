package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.jace.betterpolyplus.GameStyle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Chatting picks the chat's colours itself. Ones the user picked stay
@Pseudo
@Mixin(targets = "org.polyfrost.chatting.chat.ChatBackground", remap = false)
public class ChattingBackgroundMixin {
    @ModifyReturnValue(method = {"tint(I)I", "tintInput(I)I"}, at = @At("RETURN"))
    private static int betterpolyplus$theme(int color) {
        return GameStyle.chatBackground(color);
    }
}
