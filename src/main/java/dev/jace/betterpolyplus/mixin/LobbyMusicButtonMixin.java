package dev.jace.betterpolyplus.mixin;

import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.LobbyButtons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "org.polyfrost.polyplus.client.gui.lobbyshell.LobbyMusicButtonKt", remap = false)
public class LobbyMusicButtonMixin {
    @Inject(method = "LobbyMusicButton", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$music(CallbackInfo ci) {
        if (LobbyButtons.hides(BetterPolyPlusConfig.getShowMusic())) ci.cancel();
    }
}
