package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.CorePack;
import java.awt.image.BufferedImage;
import net.minecraft.client.render.texture.SimpleTexture;
import net.minecraft.resource.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(SimpleTexture.class)
public class WidgetTexturesMixin {
    @Shadow
    @Final
    protected Identifier location;

    @ModifyArg(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/texture/TextureUtil;upload(ILjava/awt/image/BufferedImage;ZZ)I"))
    private BufferedImage betterpolyplus$restyle(BufferedImage image) {
        return CorePack.restyle(location, image);
    }
}
