package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.GameStyle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "org.polyfrost.oneconfig.api.hud.v1.HudBackgroundMerge$Group", remap = false)
public class MergedHudMixin {
    @ModifyVariable(method = "<init>(Ljava/util/List;Ljava/util/List;IZFLjava/util/List;Lorg/polyfrost/oneconfig/api/hud/v1/HudBackgroundMerge$Shading;Ljava/util/List;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static int betterpolyplus$background(int color) {
        return GameStyle.mergedBackground(color);
    }
}
