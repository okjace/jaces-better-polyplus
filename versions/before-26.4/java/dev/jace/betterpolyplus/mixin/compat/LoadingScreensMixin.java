package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.LobbyPicture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PolyPlus paints these plain dark, which would flash between two views of the lobby. */
@Mixin(value = {GenericMessageScreen.class, LevelLoadingScreen.class}, priority = 500)
public abstract class LoadingScreensMixin extends Screen {
    protected LoadingScreensMixin(Component title) {
        super(title);
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$lobbyPicture(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Screen screen = this;
        // Portals keep their own look
        if (screen instanceof LevelLoadingScreen loading ? loading.reason != LevelLoadingScreen.Reason.OTHER : Minecraft.getInstance().level != null) return;
        if (!LobbyPicture.draw(graphics, this)) return;
        extractBlurredBackground(graphics);
        ci.cancel();
    }
}
