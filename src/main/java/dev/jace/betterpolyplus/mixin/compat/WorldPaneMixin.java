package dev.jace.betterpolyplus.mixin.compat;

import androidx.compose.runtime.Composer;
import com.llamalad7.mixinextras.sugar.Local;
import dev.jace.betterpolyplus.HostedWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The address, Bedrock and WorldEdit in PolyPlus's World panel
@Mixin(targets = "org.polyfrost.polyplus.client.gui.gamesocial.WorldPaneKt", remap = false)
public class WorldPaneMixin {
    @Inject(method = "WorldPane", at = @At(value = "INVOKE", target = "name=/^Divider$/", ordinal = 0, shift = At.Shift.AFTER))
    private static void betterpolyplus$extras(CallbackInfo ci, @Local(argsOnly = true) Composer composer) {
        HostedWorld.Panel(composer, 0);
    }
}
