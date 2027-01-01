package dev.jace.betterpolyplus.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "org.polyfrost.polyplus.client.party.PartyRepository", remap = false)
public interface PartyNoticeInvoker {
    @Invoker("retireNotice")
    void betterpolyplus$retireNotice(String invite);
}
