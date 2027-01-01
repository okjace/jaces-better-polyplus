package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.jace.betterpolyplus.LobbyBar;
import net.minecraft.client.render.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Keeps tooltips, and anything else that asks for the window's size, inside the panel
@Mixin(Window.class)
public class WindowMixin {
    @ModifyReturnValue(method = "getWidth", at = @At("RETURN"))
    private int betterpolyplus$panelWidth(int original) {
        return original - LobbyBar.takenWidth();
    }

    @ModifyReturnValue(method = "getHeight", at = @At("RETURN"))
    private int betterpolyplus$panelHeight(int original) {
        return original - LobbyBar.takenHeight();
    }
}
