package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.GameStyle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.polyfrost.vanillahud.hud.ScoreboardHud", remap = false)
public class VanillaHudScoreboardMixin {
    // Colours the user picked stay
    @ModifyReturnValue(method = "getTitleBgColor", at = @At("RETURN"))
    private int betterpolyplus$background(int color) {
        return GameStyle.mergedBackground(color);
    }

    @ModifyReturnValue(method = "getRadius", at = @At("RETURN"))
    private int betterpolyplus$corners(int radius) {
        return radius == 0 && BetterPolyPlusConfig.getStyleHud() ? 4 : radius;
    }
}
