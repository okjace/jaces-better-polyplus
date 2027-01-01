package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.GameStyle;
import org.polyfrost.oneconfig.api.hud.v1.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// VanillaHUD draws the text and backgrounds of the game's HUDs itself. It has the readable font too
@Pseudo
@Mixin(targets = "org.polyfrost.vanillahud.hud.VanillaHud", remap = false)
public class VanillaHudStyleMixin {
    @ModifyExpressionValue(method = "getTextStyle", at = @At(value = "INVOKE", target = "Lorg/polyfrost/vanillahud/hud/VanillaHud;getFont()Lorg/polyfrost/oneconfig/api/hud/v1/Font;"))
    private Font betterpolyplus$font(Font font) {
        return BetterPolyPlusConfig.getFontEverywhere() ? Font.Poppins : font;
    }

    // Colours the user picked stay
    @ModifyExpressionValue(method = "getBackgroundStyle", at = @At(value = "INVOKE", target = "Lorg/polyfrost/vanillahud/hud/VanillaHud;getBgColor()I"))
    private int betterpolyplus$background(int color) {
        return GameStyle.mergedBackground(color);
    }
}
