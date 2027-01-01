package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.HostedWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hands PolyPlus addresses to PolyPlus. Goes before PolyPlus's own hooks, which would note this as a normal server
@Mixin(value = ConnectScreen.class, priority = 500)
public class PolyPlusAddressMixin {
    @Inject(method = "startConnecting", at = @At("HEAD"), cancellable = true)
    private static void betterpolyplus$join(Screen parent, Minecraft minecraft, ServerAddress address, ServerData server, boolean quickPlay, TransferState transfer, CallbackInfo ci) {
        // A server must not be able to send its players here
        if (transfer == null && HostedWorld.join(address.getHost())) ci.cancel();
    }
}
