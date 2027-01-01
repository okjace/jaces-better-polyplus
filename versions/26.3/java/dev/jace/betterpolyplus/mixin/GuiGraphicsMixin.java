package dev.jace.betterpolyplus.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.jace.betterpolyplus.GameStyle;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Keeps tooltips, and anything else that asks for the window's size, inside the panel
@Mixin(GuiGraphicsExtractor.class)
public class GuiGraphicsMixin {
    @ModifyReturnValue(method = "guiWidth", at = @At("RETURN"))
    private int betterpolyplus$panelWidth(int original) {
        return original - LobbyBar.takenWidth();
    }

    @ModifyReturnValue(method = "guiHeight", at = @At("RETURN"))
    private int betterpolyplus$panelHeight(int original) {
        return original - LobbyBar.takenHeight();
    }

    // Every vanilla button, slider, text box, checkbox and scrollbar goes through here, and so do most mods' own
    @Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$widget(RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height, int color, CallbackInfo ci) {
        GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;
        if (LobbyWidgets.sprite(self, sprite, x, y, width, height, color) || GameStyle.sprite(self, sprite, x, y, width, height, color)) ci.cancel();
    }

    @Inject(method = "blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$listTexture(RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int regionWidth, int regionHeight, int textureWidth, int textureHeight, int color, CallbackInfo ci) {
        if (LobbyWidgets.hidesTexture(texture) || GameStyle.texture((GuiGraphicsExtractor) (Object) this, texture, x, y, u, v, width, height)) ci.cancel();
    }

    @Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$bar(RenderPipeline pipeline, Identifier sprite, int spriteWidth, int spriteHeight, int u, int v, int x, int y, int width, int height, int color, CallbackInfo ci) {
        if (GameStyle.partialSprite((GuiGraphicsExtractor) (Object) this, sprite, u, v, x, y, width, height, color)) ci.cancel();
    }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int betterpolyplus$labelColor(int color) {
        return GameStyle.labelColor(color);
    }
}
