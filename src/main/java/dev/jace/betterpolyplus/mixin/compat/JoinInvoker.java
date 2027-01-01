package dev.jace.betterpolyplus.mixin.compat;

import kotlin.coroutines.Continuation;
import org.polyfrost.polyplus.client.network.http.responses.SessionInvite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "org.polyfrost.polyplus.client.network.p2p.P2PSessionManager", remap = false)
public interface JoinInvoker {
    @Invoker("handleAcceptedInvite")
    Object betterpolyplus$join(SessionInvite invite, Continuation<? super kotlin.Unit> then);
}
