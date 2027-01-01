package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import dev.jace.betterpolyplus.ServerMenus;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Font.class)
public class FontMixin {
    // Measuring and drawing both ask here, so text keeps fitting its widgets
    @ModifyVariable(method = "getGlyphSource", at = @At("HEAD"), argsOnly = true)
    private FontDescription betterpolyplus$lobbyFont(FontDescription font) {
        return FontDescription.DEFAULT.equals(font) && (BetterPolyPlusConfig.getFontEverywhere() || LobbyBar.stylesWidgets()) ? LobbyWidgets.font() : font;
    }

    @Shadow
    private BakedGlyph getGlyph(int codepoint, Style style) {
        throw new AssertionError();
    }

    @WrapOperation(method = "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/FormattedCharSequence;accept(Lnet/minecraft/util/FormattedCharSink;)Z"))
    private boolean betterpolyplus$serverLetters(FormattedCharSequence text, FormattedCharSink sink, Operation<Boolean> original) {
        return sink instanceof Font.PreparedTextBuilder builder && ServerMenus.write(text, this::getGlyph, builder::accept) || original.call(text, sink);
    }

    @ModifyVariable(method = {
        "prepareText(Ljava/lang/String;FFIZI)Lnet/minecraft/client/gui/Font$PreparedText;",
        "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;"
    }, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean betterpolyplus$noShadow(boolean shadow) {
        return shadow && !LobbyBar.stylesWidgets();
    }

    @ModifyVariable(method = {
        "prepareText(Ljava/lang/String;FFIZI)Lnet/minecraft/client/gui/Font$PreparedText;",
        "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;"
    }, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int betterpolyplus$themeColor(int color) {
        return LobbyBar.stylesWidgets() ? LobbyWidgets.textColor(color) : color;
    }
}
