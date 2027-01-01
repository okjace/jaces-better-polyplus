package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.jace.betterpolyplus.LobbyBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "org.polyfrost.compose.minecraft.hud.HudPointer", remap = false)
public class HudPointerMixin {
    // PolyCompose only lets overlays take clicks over chat
    @ModifyReturnValue(method = "inputAllowed", at = @At("RETURN"))
    private boolean betterpolyplus$allowBar(boolean original) {
        return original || LobbyBar.visible();
    }
}
