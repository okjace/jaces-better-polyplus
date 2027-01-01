package dev.jace.betterpolyplus.mixin.compat;

import androidx.compose.runtime.Composer;
import com.llamalad7.mixinextras.sugar.Local;
import dev.jace.betterpolyplus.HostedWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// A Bedrock row under Cheats where PolyPlus asks how to host a world
@Mixin(targets = "org.polyfrost.polyplus.client.gui.SocialHostFlowKt", remap = false)
public class HostSetupMixin {
    @Inject(method = "WorldConfigurationModal$lambda$1", at = @At(value = "INVOKE", target = "name=/^FormRow$/", ordinal = 2, shift = At.Shift.AFTER))
    private static void betterpolyplus$bedrock(CallbackInfoReturnable<?> ci, @Local(argsOnly = true) Composer composer) {
        HostRowInvoker.betterpolyplus$row("Bedrock", HostedWorld.bedrockSetup, composer, 54);
    }
}
