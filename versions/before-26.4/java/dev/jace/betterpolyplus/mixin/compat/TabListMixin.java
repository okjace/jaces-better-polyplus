package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Applied first, which puts it underneath VanillaHUD's own handling of these
@Mixin(value = PlayerTabOverlay.class, priority = 500)
public class TabListMixin {
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void betterpolyplus$background(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int color, Operation<Void> original) {
        original.call(graphics, left, top, right, bottom, GameStyle.chatBackground(color));
    }
}
