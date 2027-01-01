package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.Bedrock;
import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Geyser starts with every world that's opened, so this is where the Bedrock switch has its say
@Pseudo
@Mixin(targets = "org.geysermc.geyser.platform.mod.GeyserModBootstrap", remap = false)
public class GeyserMixin {
    @Inject(method = "onGeyserEnable", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$allow(CallbackInfo ci) {
        if (!BetterPolyPlusConfig.getAllowBedrock()) {
            Bedrock.quiet = true;
            ci.cancel();
        }
    }

    @Inject(method = "onGeyserEnable", at = @At("TAIL"))
    private void betterpolyplus$started(CallbackInfo ci) {
        Bedrock.started();
    }

    @Inject(method = {"onGeyserDisable", "onGeyserShutdown"}, at = @At("TAIL"))
    private void betterpolyplus$stopped(CallbackInfo ci) {
        Bedrock.stopped();
    }
}
