package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.Game;
import dev.jace.betterpolyplus.LobbyPicture;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class LobbyPictureMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V", shift = At.Shift.AFTER))
    private void betterpolyplus$capture(CallbackInfo ci) {
        LobbyPicture.capture(Game.frame());
    }
}
