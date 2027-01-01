package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.GameStyle;
import dev.jace.betterpolyplus.LobbyBar;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
public class GuiMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;renderWithTooltip(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
    private void betterpolyplus$drawBelowBar(Screen screen, GuiGraphics graphics, int mouseX, int mouseY, float delta, Operation<Void> original) {
        GameStyle.startScreen();
        // The pointer is worked out right here in this version, see MouseHandlerMixin
        int x = mouseX - LobbyBar.marginOf(screen);
        int y = mouseY - LobbyBar.topOf(screen);
        LobbyBar.drawInset(graphics, screen, () -> original.call(screen, graphics, x, y, delta));
        LobbyBar.draw(graphics, screen);
    }
}
