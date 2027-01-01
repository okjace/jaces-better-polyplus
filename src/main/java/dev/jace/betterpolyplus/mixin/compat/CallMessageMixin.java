package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.Calls;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "org.polyfrost.polyplus.client.social.GroupsRepository", remap = false)
public class CallMessageMixin {
    @Inject(method = "notifyMessageReceived", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$ring(int group, long message, String sender, String content, CallbackInfo ci) {
        if (Calls.isCall(sender, content)) ci.cancel();
    }
}
