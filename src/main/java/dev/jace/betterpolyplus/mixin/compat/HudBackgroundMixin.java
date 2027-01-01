package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.GameStyle;
import org.polyfrost.compose.composables.PolyModifier;
import org.polyfrost.oneconfig.api.hud.v1.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Only changes what is drawn, so the settings of each HUD stay as they are
@Mixin(value = Hud.class, remap = false)
public class HudBackgroundMixin {
    @Inject(method = "hudBackground(Lorg/polyfrost/compose/composables/PolyModifier;)Lorg/polyfrost/compose/composables/PolyModifier;", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$background(PolyModifier modifier, CallbackInfoReturnable<PolyModifier> cir) {
        PolyModifier styled = GameStyle.hudBackground((Hud) (Object) this, modifier);
        if (styled != null) cir.setReturnValue(styled);
    }
}
