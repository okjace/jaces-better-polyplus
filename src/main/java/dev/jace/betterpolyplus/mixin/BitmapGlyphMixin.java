package dev.jace.betterpolyplus.mixin;

import dev.jace.betterpolyplus.ServerMenus;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.providers.BitmapProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.gui.font.providers.BitmapProvider$Glyph")
public class BitmapGlyphMixin {
    @Shadow
    @Final
    private BitmapProvider.ImageDataHolder imageData;

    @Shadow
    @Final
    private int ascent;

    @Inject(method = "bake", at = @At("RETURN"), cancellable = true)
    private void betterpolyplus$wrap(CallbackInfoReturnable<BakedGlyph> cir) {
        cir.setReturnValue(ServerMenus.wrap(cir.getReturnValue(), imageData.identifier, ascent));
    }
}
