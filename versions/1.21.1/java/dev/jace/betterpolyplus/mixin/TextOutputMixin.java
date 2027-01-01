package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.jace.betterpolyplus.GameStyle;
import dev.jace.betterpolyplus.LobbyWidgets;
import dev.jace.betterpolyplus.ServerMenus;
import dev.jace.betterpolyplus.TextPass;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Style;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Font.StringRenderOutput.class)
public abstract class TextOutputMixin implements TextPass {
    @Shadow
    @Final
    private boolean dropShadow;

    @Unique
    private BakedGlyph betterpolyplus$glyph;

    @Unique
    private GlyphInfo betterpolyplus$info;

    @Shadow
    public abstract boolean accept(int index, Style style, int codepoint);

    @Override
    public boolean betterpolyplus$accept(int index, Style style, BakedGlyph glyph, GlyphInfo info) {
        betterpolyplus$glyph = glyph;
        betterpolyplus$info = info;
        try {
            return accept(index, style, ' ');
        } finally {
            betterpolyplus$glyph = null;
            betterpolyplus$info = null;
        }
    }

    @ModifyExpressionValue(method = "accept", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/font/FontSet;getGlyphInfo(IZ)Lcom/mojang/blaze3d/font/GlyphInfo;"))
    private GlyphInfo betterpolyplus$pickedInfo(GlyphInfo info) {
        return betterpolyplus$info != null ? betterpolyplus$info : info;
    }

    @ModifyExpressionValue(method = "accept", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/font/FontSet;getGlyph(I)Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;"))
    private BakedGlyph betterpolyplus$pickedGlyph(BakedGlyph glyph) {
        return betterpolyplus$glyph != null ? betterpolyplus$glyph : glyph;
    }

    @ModifyExpressionValue(method = "accept", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/TextColor;getValue()I"))
    private int betterpolyplus$readable(int color) {
        return GameStyle.styledColor(TextPass.State.shadowed ? LobbyWidgets.readable(color) : color);
    }

    @ModifyExpressionValue(method = "accept", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/font/GlyphInfo;getShadowOffset()F"))
    private float betterpolyplus$shadowOffset(float offset, @Local(argsOnly = true) Style style) {
        return LobbyWidgets.shadowOffset(style, offset);
    }

    @ModifyExpressionValue(method = "accept", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/font/GlyphInfo;getBoldOffset()F"))
    private float betterpolyplus$boldOffset(float offset, @Local(argsOnly = true) Style style) {
        return LobbyWidgets.boldOffset(style, offset);
    }

    @WrapOperation(method = "accept", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;renderChar(Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;ZZFFFLorg/joml/Matrix4f;Lcom/mojang/blaze3d/vertex/VertexConsumer;FFFFI)V"))
    private void betterpolyplus$shadowColor(Font font, BakedGlyph glyph, boolean bold, boolean italic, float boldOffset, float x, float y, Matrix4f pose, VertexConsumer buffer, float red, float green, float blue, float alpha, int light, Operation<Void> original, @Local(argsOnly = true) Style style) {
        if (dropShadow) {
            glyph = ServerMenus.shadowOf(glyph);
            int before = Math.round(alpha * 255) << 24 | Math.round(red * 255) << 16 | Math.round(green * 255) << 8 | Math.round(blue * 255);
            int after = LobbyWidgets.shadowColor(style, before);
            if (after != before) {
                red = (after >> 16 & 0xFF) / 255f;
                green = (after >> 8 & 0xFF) / 255f;
                blue = (after & 0xFF) / 255f;
                alpha = (after >>> 24) / 255f;
            }
        }
        original.call(font, glyph, bold, italic, boldOffset, x, y, pose, buffer, red, green, blue, alpha, light);
    }
}
