package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.Bedrock;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Drops the chat message about Geyser having started when it hasn't
@Mixin(LocalPlayer.class)
public class GeyserMessageMixin {
    @Inject(method = "displayClientMessage", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$quiet(Component message, boolean overlay, CallbackInfo ci) {
        if (Bedrock.quiet && message.getString().contains("Geyser")) ci.cancel();
    }
}
