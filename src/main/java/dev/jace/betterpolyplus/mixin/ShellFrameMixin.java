package dev.jace.betterpolyplus.mixin;

import androidx.compose.runtime.Composer;
import androidx.compose.ui.Modifier;
import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.LobbyBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "org.polyfrost.polyplus.client.gui.screens.ShellFrameKt", remap = false)
public class ShellFrameMixin {
    @Inject(method = "NavRow", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$fullBar(Modifier modifier, Composer composer, int changed, CallbackInfo ci) {
        if (!BetterPolyPlusConfig.getButtonsEverywhere()) return;
        LobbyBar.ShellBar(modifier, composer, changed);
        ci.cancel();
    }
}
