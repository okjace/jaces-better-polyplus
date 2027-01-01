package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.jace.betterpolyplus.LobbyButtons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "org.polyfrost.polyplus.client.gui.lobbyshell.LobbyDockKt", remap = false)
public class LobbyDockMixin {
    @Inject(method = "name=/^DockTile-/", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$tile(CallbackInfo ci, @Local(argsOnly = true) String label) {
        if (LobbyButtons.hidesDockTile(label)) ci.cancel();
    }
}
