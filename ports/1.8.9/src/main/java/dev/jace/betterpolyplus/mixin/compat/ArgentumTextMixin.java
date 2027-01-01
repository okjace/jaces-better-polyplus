package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.Letters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Argentum draws text all at once in the game's font. It leaves alone what it can't draw, which this makes the restyled text
@Pseudo
@Mixin(targets = "dev.rdh.argentum.impl.render.gui.TextBatcher", remap = false)
public class ArgentumTextMixin {
    @Shadow
    private int elementBatchDepth;

    @Shadow
    private Runnable beforeImmediateText;

    @Inject(method = {"begin", "holdShadow"}, at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$leave(CallbackInfoReturnable<Float> cir) {
        if (Letters.drawing) cir.setReturnValue(Float.NaN);
    }

    // What belongs behind the text has to be drawn before it
    @Inject(method = "shouldFlushBeforeImmediate", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$flush(CallbackInfoReturnable<Boolean> cir) {
        if (Letters.drawing) cir.setReturnValue(elementBatchDepth > 0 && beforeImmediateText != null);
    }
}
