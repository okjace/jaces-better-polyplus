package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.CorePack;
import net.minecraft.resource.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// VanillaHUD reads the game's pictures from their files, or takes the loaded ones when it can't. Those have the new look
@Pseudo
@Mixin(targets = "org.polyfrost.vanillahud.render.SpriteBitmaps", remap = false)
public class VanillaHudPicturesMixin {
    @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$loaded(Identifier texture, CallbackInfoReturnable<Object> cir) {
        if (CorePack.restyles(texture)) cir.setReturnValue(null);
    }
}
