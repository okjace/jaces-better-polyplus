package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.Calls;
import org.polyfrost.polyplus.client.network.http.responses.PartyInvite;
import org.polyfrost.polyplus.client.network.http.responses.PartyInviteStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "org.polyfrost.polyplus.client.party.PartyRepository", remap = false)
public class CallInviteMixin {
    // The invite is on PolyPlus's list by then, so only its notice is replaced
    @Inject(method = "onInviteReceived", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polyplus/client/social/SocialOverlay;isShowing()Z"), cancellable = true)
    private void betterpolyplus$ring(PartyInvite invite, CallbackInfo ci) {
        if (Calls.rings(invite)) ci.cancel();
    }

    @Inject(method = "onInviteUpdated", at = @At("HEAD"))
    private void betterpolyplus$changed(String id, PartyInviteStatus status, CallbackInfo ci) {
        Calls.inviteChanged(id, status);
    }
}
