package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.platform.NativeImage;
import dev.jace.betterpolyplus.ServerMenus;
import net.minecraft.client.gui.font.providers.BitmapProvider;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BitmapProvider.Definition.class)
public class BitmapFontMixin {
    @Shadow
    @Final
    private Identifier file;

    @Shadow
    @Final
    private int[][] codepointGrid;

    @ModifyExpressionValue(method = "load", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;read(Lcom/mojang/blaze3d/platform/NativeImage$Format;Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;"))
    private NativeImage betterpolyplus$restyle(NativeImage image) {
        return ServerMenus.remember(file, ServerMenus.restyle(file, image, codepointGrid[0].length));
    }
}
