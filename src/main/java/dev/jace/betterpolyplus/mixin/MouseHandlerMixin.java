package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.Window;
import dev.jace.betterpolyplus.Game;
import dev.jace.betterpolyplus.LobbyBar;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    // Every screen reads the pointer through here, so they all see it relative to where they were moved to
    @ModifyReturnValue(method = "getScaledYPos(Lcom/mojang/blaze3d/platform/Window;)D", at = @At("RETURN"))
    private double betterpolyplus$belowBar(double original, Window window) {
        return original - LobbyBar.topOf(Game.screen());
    }

    @ModifyReturnValue(method = "getScaledXPos(Lcom/mojang/blaze3d/platform/Window;)D", at = @At("RETURN"))
    private double betterpolyplus$insidePanel(double original, Window window) {
        return original - LobbyBar.marginOf(Game.screen());
    }
}
