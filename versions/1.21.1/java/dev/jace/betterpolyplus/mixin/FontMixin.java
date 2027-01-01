package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.font.GlyphInfo;
import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.GameStyle;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import dev.jace.betterpolyplus.ServerMenus;
import dev.jace.betterpolyplus.TextPass;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Font.class)
public abstract class FontMixin {
    @Shadow
    @Final
    boolean filterFishyGlyphs;

    @Shadow
    abstract FontSet getFontSet(ResourceLocation font);

    // Measuring and drawing both ask here, so text keeps fitting its widgets
    @ModifyVariable(method = "getFontSet", at = @At("HEAD"), argsOnly = true)
    private ResourceLocation betterpolyplus$lobbyFont(ResourceLocation font) {
        return Style.DEFAULT_FONT.equals(font) && (BetterPolyPlusConfig.getFontEverywhere() || LobbyBar.stylesWidgets()) ? LobbyWidgets.font() : font;
    }

    @Unique
    private ServerMenus.Found betterpolyplus$find(int codepoint, Style style) {
        FontSet font = getFontSet(style.getFont());
        GlyphInfo info = font.getGlyphInfo(codepoint, filterFishyGlyphs);
        return new ServerMenus.Found(style.isObfuscated() && codepoint != ' ' ? font.getRandomGlyph(info) : font.getGlyph(codepoint), info);
    }

    @WrapOperation(method = "renderText(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)F", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/FormattedCharSequence;accept(Lnet/minecraft/util/FormattedCharSink;)Z"))
    private boolean betterpolyplus$serverLetters(FormattedCharSequence text, FormattedCharSink sink, Operation<Boolean> original) {
        return sink instanceof TextPass output && ServerMenus.write(text, this::betterpolyplus$find, output::betterpolyplus$accept) || original.call(text, sink);
    }

    @WrapMethod(method = "drawInternal(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I")
    private int betterpolyplus$string(String text, float x, float y, int color, boolean shadow, Matrix4f pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light, boolean bidirectional, Operation<Integer> original) {
        boolean outer = TextPass.State.shadowed;
        boolean shadowed = TextPass.State.shadowed = shadow && !LobbyBar.stylesWidgets();
        try {
            return original.call(text, x, y, betterpolyplus$color(color, shadowed), shadowed, pose, buffers, mode, background, light, bidirectional);
        } finally {
            TextPass.State.shadowed = outer;
        }
    }

    @WrapMethod(method = "drawInternal(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I")
    private int betterpolyplus$sequence(FormattedCharSequence text, float x, float y, int color, boolean shadow, Matrix4f pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light, Operation<Integer> original) {
        boolean outer = TextPass.State.shadowed;
        boolean shadowed = TextPass.State.shadowed = shadow && !LobbyBar.stylesWidgets();
        try {
            return original.call(text, x, y, betterpolyplus$color(color, shadowed), shadowed, pose, buffers, mode, background, light);
        } finally {
            TextPass.State.shadowed = outer;
        }
    }

    @Unique
    private static int betterpolyplus$color(int color, boolean shadowed) {
        int themed = LobbyBar.stylesWidgets() ? LobbyWidgets.textColor(color) : color;
        return GameStyle.styledColor(shadowed ? LobbyWidgets.readable(themed) : themed);
    }
}
