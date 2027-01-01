package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.jace.betterpolyplus.Menus;
import net.minecraft.client.Minecraft;
import org.polyfrost.polyplus.client.lobby.LobbyAmbience;
import org.polyfrost.polyplus.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = LobbyAmbience.class, remap = false)
public class LobbyAmbienceMixin {
    @ModifyReturnValue(method = "lobbyUp", at = @At("RETURN"))
    private boolean betterpolyplus$playEverywhere(boolean original, Minecraft mc) {
        return Menus.playsMusic(original);
    }

    // There is no lobby scene to wait for inside a world
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polyplus/client/lobby/LobbyScene;getPhase()Lorg/polyfrost/polyplus/client/lobby/LobbyScene$Phase;"))
    private LobbyScene.Phase betterpolyplus$playWhilePaused(LobbyScene.Phase original) {
        return Menus.pauseMusic() ? LobbyScene.Phase.READY : original;
    }
}
