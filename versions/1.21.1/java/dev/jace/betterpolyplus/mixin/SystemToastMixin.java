package dev.jace.betterpolyplus.mixin;

import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Larger ones are put together from strips of the sprite, the first of which makes room for the whole box
@Mixin(SystemToast.class)
public class SystemToastMixin {
    @Unique
    private static final ResourceLocation betterpolyplus$BACKGROUND = ResourceLocation.withDefaultNamespace("toast/system");

    @Unique
    private boolean betterpolyplus$drawn;

    @Inject(method = "renderBackgroundRow", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$box(GuiGraphics graphics, int width, int v, int y, int height, CallbackInfo ci) {
        if (y == 0) betterpolyplus$drawn = GameStyle.sprite(graphics, betterpolyplus$BACKGROUND, 0, 0, width, ((Toast) this).height(), -1);
        if (betterpolyplus$drawn) ci.cancel();
    }
}
