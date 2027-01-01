package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Drawn as a body with separate edges, of which the body stays
@Mixin(Screen.class)
public class TooltipMixin {
    private static final String FILL = "Lnet/minecraft/client/gui/screen/Screen;fillGradient(IIIIII)V";

    @WrapOperation(method = "renderTooltip(Ljava/util/List;II)V", at = @At(value = "INVOKE", target = FILL, ordinal = 2))
    private void betterpolyplus$body(Screen screen, int left, int top, int right, int bottom, int from, int to, Operation<Void> original) {
        if (BetterPolyPlusConfig.getStyleTooltips()) GameStyle.tooltip(left, top, right, bottom, screen.drawOffset);
        else original.call(screen, left, top, right, bottom, from, to);
    }

    @WrapOperation(method = "renderTooltip(Ljava/util/List;II)V", at = {
        @At(value = "INVOKE", target = FILL, ordinal = 0), @At(value = "INVOKE", target = FILL, ordinal = 1), @At(value = "INVOKE", target = FILL, ordinal = 3),
        @At(value = "INVOKE", target = FILL, ordinal = 4), @At(value = "INVOKE", target = FILL, ordinal = 5), @At(value = "INVOKE", target = FILL, ordinal = 6),
        @At(value = "INVOKE", target = FILL, ordinal = 7), @At(value = "INVOKE", target = FILL, ordinal = 8)
    })
    private void betterpolyplus$edge(Screen screen, int left, int top, int right, int bottom, int from, int to, Operation<Void> original) {
        if (!BetterPolyPlusConfig.getStyleTooltips()) original.call(screen, left, top, right, bottom, from, to);
    }
}
