package dev.jace.betterpolyplus.mixin;

import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ButtonWidget.class)
public class ButtonWidgetMixin {
    @Shadow
    public boolean active;

    @Inject(method = "render", at = @At("HEAD"))
    private void betterpolyplus$start(CallbackInfo ci) {
        LobbyWidgets.startButton(active);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void betterpolyplus$end(CallbackInfo ci) {
        LobbyWidgets.startButton(false);
    }
}
