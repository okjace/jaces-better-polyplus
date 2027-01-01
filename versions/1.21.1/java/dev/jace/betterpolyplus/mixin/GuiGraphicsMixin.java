package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.jace.betterpolyplus.Game;
import dev.jace.betterpolyplus.GameStyle;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Keeps tooltips, and anything else that asks for the window's size, inside the panel
@Mixin(GuiGraphics.class)
public class GuiGraphicsMixin {
    @ModifyReturnValue(method = "guiWidth", at = @At("RETURN"))
    private int betterpolyplus$panelWidth(int original) {
        return original - LobbyBar.takenWidth();
    }

    @ModifyReturnValue(method = "guiHeight", at = @At("RETURN"))
    private int betterpolyplus$panelHeight(int original) {
        return original - LobbyBar.takenHeight();
    }

    // In this version cut-outs don't move along with the screen
    @WrapMethod(method = "enableScissor")
    private void betterpolyplus$scissor(int left, int top, int right, int bottom, Operation<Void> original) {
        int x = LobbyBar.insetLeft();
        int y = LobbyBar.insetTop();
        original.call(left + x, top + y, right + x, bottom + y);
    }

    @WrapMethod(method = "containsPointInScissor")
    private boolean betterpolyplus$scissorPoint(int x, int y, Operation<Boolean> original) {
        return original.call(x + LobbyBar.insetLeft(), y + LobbyBar.insetTop());
    }

    // Every vanilla button, slider, text box, checkbox and scrollbar goes through here, and so do most mods' own
    @Inject(method = "blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIII)V", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$widget(ResourceLocation sprite, int x, int y, int z, int width, int height, CallbackInfo ci) {
        GuiGraphics self = (GuiGraphics) (Object) this;
        int tint = Game.tint();
        if (LobbyWidgets.sprite(self, sprite, x, y, width, height, tint) || GameStyle.sprite(self, sprite, x, y, width, height, tint)) ci.cancel();
    }

    @Inject(method = "blit(Lnet/minecraft/resources/ResourceLocation;IIIIIIIFFII)V", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$listTexture(ResourceLocation texture, int left, int right, int top, int bottom, int z, int regionWidth, int regionHeight, float u, float v, int textureWidth, int textureHeight, CallbackInfo ci) {
        if (LobbyWidgets.hidesTexture(texture) || GameStyle.texture((GuiGraphics) (Object) this, texture, left, top, u, v, right - left, bottom - top)) ci.cancel();
    }

    @Inject(method = "blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIIIIIII)V", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$bar(ResourceLocation sprite, int spriteWidth, int spriteHeight, int u, int v, int x, int y, int z, int width, int height, CallbackInfo ci) {
        if (GameStyle.partialSprite((GuiGraphics) (Object) this, sprite, u, v, x, y, width, height, Game.tint())) ci.cancel();
    }

    @WrapMethod(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I")
    private int betterpolyplus$sequence(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow, Operation<Integer> original) {
        LobbyWidgets.setPreparingGuiText(true);
        try {
            return original.call(font, text, x, y, GameStyle.labelColor(color), shadow);
        } finally {
            LobbyWidgets.setPreparingGuiText(false);
        }
    }

    @WrapMethod(method = "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I")
    private int betterpolyplus$string(Font font, String text, int x, int y, int color, boolean shadow, Operation<Integer> original) {
        LobbyWidgets.setPreparingGuiText(true);
        try {
            return original.call(font, text, x, y, GameStyle.labelColor(color), shadow);
        } finally {
            LobbyWidgets.setPreparingGuiText(false);
        }
    }
}
