package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.jace.betterpolyplus.LobbyButtons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "org.polyfrost.polyplus.client.gui.lobbyshell.LobbyPage", remap = false)
public class LobbyPageMixin {
    @ModifyReturnValue(method = "getHidden", at = @At("RETURN"))
    private boolean betterpolyplus$hideTab(boolean original) {
        return original || LobbyButtons.hidesPage(this);
    }
}
