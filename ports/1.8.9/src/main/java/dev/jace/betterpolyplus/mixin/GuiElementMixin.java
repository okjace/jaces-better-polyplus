package dev.jace.betterpolyplus.mixin;

import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.gui.GuiElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Nearly all of the game's interface is cut out of a few pictures here
@Mixin(GuiElement.class)
public class GuiElementMixin {
    @Shadow
    protected float drawOffset;

    @Inject(method = "drawTexture(IIIIII)V", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$piece(int x, int y, int u, int v, int width, int height, CallbackInfo ci) {
        if (GameStyle.draw(x, y, u, v, width, height, drawOffset)) ci.cancel();
    }

    @Inject(method = "drawTexture(FFIIII)V", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$smoothPiece(float x, float y, int u, int v, int width, int height, CallbackInfo ci) {
        if (GameStyle.draw(x, y, u, v, width, height, drawOffset)) ci.cancel();
    }
}
