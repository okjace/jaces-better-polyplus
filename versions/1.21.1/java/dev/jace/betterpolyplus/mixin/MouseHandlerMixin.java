package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.LobbyBar;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Screens see the pointer relative to where they were moved to. The game works out its place anew for each kind of event. */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    // Pressed, released
    @ModifyVariable(method = {"method_1611", "method_1605"}, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static double betterpolyplus$buttonX(double x, boolean[] handled, Screen screen) {
        return x - LobbyBar.marginOf(screen);
    }

    @ModifyVariable(method = {"method_1611", "method_1605"}, at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static double betterpolyplus$buttonY(double y, boolean[] handled, Screen screen) {
        return y - LobbyBar.topOf(screen);
    }

    // Moved
    @ModifyVariable(method = "method_55794", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static double betterpolyplus$moveX(double x, Screen screen) {
        return x - LobbyBar.marginOf(screen);
    }

    @ModifyVariable(method = "method_55794", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static double betterpolyplus$moveY(double y, Screen screen) {
        return y - LobbyBar.topOf(screen);
    }

    // Dragged
    @ModifyVariable(method = "method_55795", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double betterpolyplus$dragX(double x, Screen screen) {
        return x - LobbyBar.marginOf(screen);
    }

    @ModifyVariable(method = "method_55795", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private double betterpolyplus$dragY(double y, Screen screen) {
        return y - LobbyBar.topOf(screen);
    }

    @WrapOperation(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"))
    private boolean betterpolyplus$scroll(Screen screen, double x, double y, double sideways, double down, Operation<Boolean> original) {
        return original.call(screen, x - LobbyBar.marginOf(screen), y - LobbyBar.topOf(screen), sideways, down);
    }
}
