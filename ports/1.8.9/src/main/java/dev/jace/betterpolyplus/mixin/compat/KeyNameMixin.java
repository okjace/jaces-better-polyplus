package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.LobbyBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Written a little higher than the text on the buttons beside them
@Mixin(targets = "net.minecraft.client.gui.screen.menu.options.ControlsListWidget$KeyBindingEntry")
public class KeyNameMixin {
    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/TextRenderer;draw(Ljava/lang/String;III)I"), index = 2)
    private int betterpolyplus$level(int y) {
        return LobbyBar.stylesWidgets() ? y + 2 : y;
    }
}
