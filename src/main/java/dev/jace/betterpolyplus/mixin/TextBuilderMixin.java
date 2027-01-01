package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.jace.betterpolyplus.GameStyle;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Font.PreparedTextBuilder.class)
public class TextBuilderMixin {
    @Shadow
    @Final
    private boolean drawShadow;

    @ModifyReturnValue(method = "getTextColor", at = @At("RETURN"))
    private int betterpolyplus$readable(int color) {
        return GameStyle.styledColor(drawShadow ? LobbyWidgets.readable(color) : color);
    }

    @ModifyReturnValue(method = "getShadowColor", at = @At("RETURN"))
    private int betterpolyplus$shadowColor(int color, Style style, int textColor) {
        return LobbyWidgets.shadowColor(style, color);
    }

    @ModifyExpressionValue(method = "accept(ILnet/minecraft/network/chat/Style;Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;)Z", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/font/GlyphInfo;getShadowOffset()F"))
    private float betterpolyplus$shadowOffset(float offset, int index, Style style, BakedGlyph glyph) {
        return LobbyWidgets.shadowOffset(style, offset);
    }

    @ModifyExpressionValue(method = "accept(ILnet/minecraft/network/chat/Style;Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;)Z", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/font/GlyphInfo;getBoldOffset()F"))
    private float betterpolyplus$boldOffset(float offset, int index, Style style, BakedGlyph glyph) {
        return LobbyWidgets.boldOffset(style, offset);
    }
}
