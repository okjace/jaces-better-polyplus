package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.Menus;
import org.polyfrost.polyplus.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = LobbyScene.class, remap = false)
public class LobbySceneMixin {
    // PolyPlus only shows the scene behind its own screens and OneConfig
    @WrapOperation(method = "shown", at = @At(value = "INVOKE", target = "Lorg/polyfrost/oneconfig/api/ui/v1/OneConfigUI;isOneConfigScreen(Ljava/lang/Object;)Z"))
    private boolean betterpolyplus$showEverywhere(Object screen, Operation<Boolean> original) {
        return original.call(screen) || Menus.showsScene(screen);
    }
}
