package dev.jace.betterpolyplus.mixin;

import dev.jace.betterpolyplus.GameStyle;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyPicture;
import dev.jace.betterpolyplus.LobbyWidgets;
import dev.jace.betterpolyplus.MenuInset;
import dev.jace.betterpolyplus.Menus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.polyplus.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Runs before PolyPlus's own hooks into the same methods
@Mixin(value = Screen.class, priority = 500)
public abstract class ScreenMixin implements MenuInset {
    @Unique
    private static final int betterpolyplus$BACKDROP = 0xFF11171C;

    @Shadow
    public int width;

    @Shadow
    public int height;

    @Unique
    private int betterpolyplus$top;

    @Unique
    private int betterpolyplus$margin;

    @Shadow
    protected abstract void extractBlurredBackground(GuiGraphicsExtractor graphics);

    @Override
    public int betterpolyplus$top() {
        return betterpolyplus$top;
    }

    @Override
    public int betterpolyplus$margin() {
        return betterpolyplus$margin;
    }

    @Override
    public void betterpolyplus$setInset(int top, int margin) {
        betterpolyplus$top = top;
        betterpolyplus$margin = margin;
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$keepScene(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!LobbyScene.showing()) {
            // PolyPlus paints these solid
            if (Menus.needsPicture((Screen) (Object) this) && LobbyPicture.draw(graphics, (Screen) (Object) this)) {
                extractBlurredBackground(graphics);
                ci.cancel();
                return;
            }
            int top = betterpolyplus$top;
            int margin = betterpolyplus$margin;
            if (top > 0 && Minecraft.getInstance().level == null) graphics.fill(-margin - LobbyWidgets.PADDING, -top, width + margin + LobbyWidgets.PADDING, height + margin, betterpolyplus$BACKDROP);
            return;
        }
        // PolyPlus paints this one solid
        if ((Object) this instanceof DisconnectedScreen && Menus.showsScene(this)) {
            extractBlurredBackground(graphics);
            ci.cancel();
        }
    }

    // The game's own backdrop, seen until the scene is ready
    @Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$lobbyPicture(GuiGraphicsExtractor graphics, float delta, CallbackInfo ci) {
        if (LobbyPicture.replacePanorama(graphics, (Screen) (Object) this)) ci.cancel();
    }

    @Inject(method = "extractBlurredBackground", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$keepSharp(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (Menus.keepsSharp((Screen) (Object) this)) ci.cancel();
    }

    // For screens whose background was replaced by another mod, which then never asks for the tint
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void betterpolyplus$ensurePanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        betterpolyplus$panel(graphics);
    }

    @Unique
    private void betterpolyplus$panel(GuiGraphicsExtractor graphics) {
        if (betterpolyplus$top != 0 && GameStyle.takeMenuPanel()) LobbyWidgets.panel(graphics, width, height, LobbyBar.paddingOf((Screen) (Object) this));
    }

    // The lobby's panel takes the place of the flat tint, after the scene behind it was blurred
    @Inject(method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$drawPanel(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (betterpolyplus$top == 0) return;
        betterpolyplus$panel(graphics);
        ci.cancel();
    }
}
