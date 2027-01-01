package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.LobbyPicture;
import net.minecraft.client.render.ProgressRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// PolyPlus paints this plain dark, which would flash between two views of the lobby
@Mixin(value = ProgressRenderer.class, priority = 1500)
public class ProgressMixin {
    @Inject(method = "progressStagePercentage", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/vertex/Tesselator;end()V", ordinal = 0, shift = At.Shift.AFTER))
    private void betterpolyplus$lobby(CallbackInfo ci) {
        LobbyPicture.fill();
    }
}
