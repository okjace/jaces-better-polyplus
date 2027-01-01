package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.jace.betterpolyplus.Menus;
import org.polyfrost.polyplus.client.gui.screens.ScreenRouter;
import org.polyfrost.polyplus.client.gui.screens.ScreenShell;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ScreenRouter.class, remap = false)
public class ScreenRouterMixin {
    @ModifyExpressionValue(method = "route", at = {
            @At(value = "INVOKE", target = "Lorg/polyfrost/polyplus/client/PolyPlusScreensConfig;getCustomSettings()Z"),
            @At(value = "INVOKE", target = "Lorg/polyfrost/polyplus/client/PolyPlusScreensConfig;getCustomWorlds()Z"),
            @At(value = "INVOKE", target = "Lorg/polyfrost/polyplus/client/PolyPlusScreensConfig;getCustomConnecting()Z"),
            @At(value = "INVOKE", target = "Lorg/polyfrost/polyplus/client/PolyPlusScreensConfig;getCustomRealms()Z"),
    })
    private static boolean betterpolyplus$useLobbyPages(boolean original) {
        return original || Menus.lobbyStyle();
    }

    // Menus opened from a screen PolyPlus doesn't know would otherwise get its older floating window
    @ModifyReturnValue(method = "fallbackShell", at = @At("RETURN"))
    private ScreenShell betterpolyplus$stayInLobby(ScreenShell original) {
        return original == ScreenShell.Menu && Menus.lobbyStyle() ? ScreenShell.Lobby : original;
    }
}
