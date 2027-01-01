package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.HostedWorld;
import org.polyfrost.polyplus.client.lobby.LobbyScene;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.menu.multiplayer.ConnectScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hands PolyPlus addresses to PolyPlus. Goes around PolyPlus's own hooks, which would note this as a normal server
@Mixin(value = ConnectScreen.class, priority = 1500)
public abstract class PolyPlusAddressMixin extends Screen {
    @Shadow
    @Final
    private Screen parent;

    @Unique
    private boolean betterpolyplus$handedOver;

    @Inject(method = "connect", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$join(String address, int port, CallbackInfo ci) {
        if (!HostedWorld.join(address)) return;
        betterpolyplus$handedOver = true;
        ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$leave(CallbackInfo ci) {
        if (!betterpolyplus$handedOver) return;
        LobbyScene.INSTANCE.arrive();
        minecraft.openScreen(parent);
        ci.cancel();
    }
}
