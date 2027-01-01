package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kotlin.jvm.functions.Function0;
import net.fabricmc.fabric.impl.networking.client.ClientConfigurationNetworkAddon;
import net.fabricmc.fabric.impl.networking.client.ClientNetworkingImpl;
import org.polyfrost.polyplus.client.lobby.LobbyCompat;
import org.polyfrost.polyplus.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The lobby builds its scene around a pretend connection. Fabric refuses to create one while a server is configuring
 * the real connection, as on the "Reconfiguring" screen, so the real one is put aside for that moment.
 */
@Mixin(value = LobbyScene.class, remap = false)
public class LobbyDuringConfigurationMixin {
    @WrapOperation(method = "build", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polyplus/client/lobby/LobbyCompat;quietly(Lkotlin/jvm/functions/Function0;)Ljava/lang/Object;"))
    private Object betterpolyplus$pretendConnection(LobbyCompat compat, Function0<?> create, Operation<Object> original) {
        ClientConfigurationNetworkAddon configuring = ClientNetworkingImpl.getClientConfigurationAddon();
        if (configuring == null) return original.call(compat, create);
        ClientNetworkingImpl.setClientConfigurationAddon(null);
        try {
            return original.call(compat, create);
        } finally {
            // Nothing of the pretend connection may be left for the real one to run into
            ClientNetworkingImpl.setClientPlayAddon(null);
            ClientNetworkingImpl.setClientConfigurationAddon(configuring);
        }
    }
}
