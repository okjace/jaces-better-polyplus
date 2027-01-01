package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.GameStyle;
import dev.jace.betterpolyplus.LobbyBar;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @WrapOperation(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/Screen;render(IIF)V"))
    private void betterpolyplus$drawBelowBar(Screen screen, int mouseX, int mouseY, float delta, Operation<Void> original) {
        GameStyle.startScreen();
        int x = mouseX - LobbyBar.marginOf(screen);
        int y = mouseY - LobbyBar.topOf(screen);
        LobbyBar.drawInset(screen, () -> original.call(screen, x, y, delta));
        LobbyBar.draw(screen);
    }

    @Inject(method = "render(FJ)V", at = @At("RETURN"))
    private void betterpolyplus$done(CallbackInfo ci) {
        GameStyle.startScreen();
    }
}
