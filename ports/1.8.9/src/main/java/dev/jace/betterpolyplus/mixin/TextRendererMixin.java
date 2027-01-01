package dev.jace.betterpolyplus.mixin;

import net.minecraft.client.render.platform.GlStateManager;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.GameStyle;
import dev.jace.betterpolyplus.Letters;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import dev.jace.betterpolyplus.TextLook;
import net.minecraft.client.render.TextRenderer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// First, as mods that speed text up replace all of this
@Mixin(value = TextRenderer.class, priority = 500)
public abstract class TextRendererMixin {
    @Shadow
    private float x;

    @Shadow
    private float y;

    @Shadow
    private boolean bold;

    @Unique
    private boolean betterpolyplus$replaced;

    @Unique
    private boolean betterpolyplus$shadow;

    @Unique
    private boolean betterpolyplus$again;

    // Negative for letters that aren't in the font
    @Unique
    private float betterpolyplus$advance;

    @WrapMethod(method = "draw(Ljava/lang/String;FFIZ)I")
    private int betterpolyplus$draw(String text, float x, float y, int color, boolean shadow, Operation<Integer> original) {
        int[] end = {0};
        betterpolyplus$style(text, color, shadow, (themed, shaded) -> end[0] = original.call(text, x, y, themed, shaded));
        return end[0];
    }

    @WrapMethod(method = "splitAndDraw")
    private void betterpolyplus$drawLines(String text, int x, int y, int width, int color, Operation<Void> original) {
        betterpolyplus$style(text, color, false, (themed, shaded) -> original.call(text, x, y, width, themed));
    }

    @Unique
    private void betterpolyplus$style(String text, int color, boolean shadow, TextLook draw) {
        boolean menu = LobbyBar.stylesWidgets();
        int themed = GameStyle.styledColor(menu || LobbyWidgets.styled() ? LobbyWidgets.textColor(color) : color);
        if (text == null || !Letters.replaces((TextRenderer) (Object) this)) {
            draw.draw(themed, shadow);
            return;
        }
        if ((themed & 0xFC000000) == 0) themed |= 0xFF000000;
        boolean blending = Letters.startBlending();
        if (!blending) themed |= 0xFF000000;
        boolean before = betterpolyplus$replaced;
        betterpolyplus$replaced = true;
        Letters.drawing = true;
        try {
            draw.draw(shadow && !menu ? LobbyWidgets.readable(themed) : themed, shadow && !menu);
        } finally {
            betterpolyplus$replaced = before;
            Letters.drawing = before;
            betterpolyplus$shadow = false;
            if (!blending) GlStateManager.disableBlend();
        }
    }

    @WrapOperation(method = "draw(Ljava/lang/String;FFIZ)I", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/TextRenderer;drawLayer(Ljava/lang/String;FFIZ)I"))
    private int betterpolyplus$layer(TextRenderer self, String text, float x, float y, int color, boolean shadow, Operation<Integer> original) {
        betterpolyplus$shadow = shadow;
        if (betterpolyplus$replaced && shadow) {
            float back = 1 - Letters.offset();
            x -= back;
            y -= back;
        }
        return original.call(self, text, x, y, color, shadow);
    }

    // Close to black instead of a darker shade of the text, so the edges of the letters stand out
    @WrapOperation(method = {"drawLayer(Ljava/lang/String;FFIZ)I", "drawLayer(Ljava/lang/String;Z)V"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;color4f(FFFF)V"))
    private void betterpolyplus$color(float red, float green, float blue, float alpha, Operation<Void> original) {
        if (!betterpolyplus$replaced) {
            original.call(red, green, blue, alpha);
        } else if (betterpolyplus$shadow) {
            original.call(0f, 0f, 0f, alpha * 0.8f);
        } else {
            int color = Math.round(red * 255) << 16 | Math.round(green * 255) << 8 | Math.round(blue * 255);
            int themed = GameStyle.styledColor(LobbyWidgets.readable(color));
            if (themed == color) original.call(red, green, blue, alpha);
            else original.call((themed >> 16 & 0xFF) / 255f, (themed >> 8 & 0xFF) / 255f, (themed & 0xFF) / 255f, alpha);
        }
    }

    @Inject(method = "drawGlyph", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$glyph(char letter, boolean italic, CallbackInfoReturnable<Float> cir) {
        betterpolyplus$advance = -1;
        if (!betterpolyplus$replaced) return;
        // Bold letters are drawn twice, a pixel apart
        float back = bold && betterpolyplus$again ? 1 - Letters.offset() : 0;
        float advance = Letters.draw(letter, x - back, y, italic);
        if (advance < 0) return;
        betterpolyplus$again = bold && !betterpolyplus$again;
        betterpolyplus$advance = bold ? advance + Letters.offset() : advance;
        cir.setReturnValue(advance);
    }

    @Inject(method = "drawLayer(Ljava/lang/String;Z)V", at = @At("HEAD"))
    private void betterpolyplus$start(CallbackInfo ci) {
        betterpolyplus$again = false;
    }

    // The game only moves on by whole pixels
    @WrapOperation(method = "drawLayer(Ljava/lang/String;Z)V", at = @At(value = "FIELD", target = "Lnet/minecraft/client/render/TextRenderer;x:F", opcode = Opcodes.PUTFIELD, ordinal = 6))
    private void betterpolyplus$move(TextRenderer self, float next, Operation<Void> original) {
        original.call(self, betterpolyplus$replaced && betterpolyplus$advance >= 0 ? x + betterpolyplus$advance : next);
    }

    @Inject(method = "getWidth(Ljava/lang/String;)I", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$width(String text, CallbackInfoReturnable<Integer> cir) {
        if (text != null && Letters.replaces((TextRenderer) (Object) this)) cir.setReturnValue(Letters.width((TextRenderer) (Object) this, text));
    }

    @Inject(method = "getWidth(C)I", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$letterWidth(char letter, CallbackInfoReturnable<Integer> cir) {
        if (letter == '\u00a7' || !Letters.replaces((TextRenderer) (Object) this)) return;
        float advance = Letters.advance(letter);
        if (advance >= 0) cir.setReturnValue(Math.round(advance));
    }

    @Inject(method = "trim(Ljava/lang/String;IZ)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$trim(String text, int width, boolean fromEnd, CallbackInfoReturnable<String> cir) {
        if (Letters.replaces((TextRenderer) (Object) this)) cir.setReturnValue(Letters.trim((TextRenderer) (Object) this, text, width, fromEnd));
    }

    @Inject(method = "indexAtWidth", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$break(String text, int width, CallbackInfoReturnable<Integer> cir) {
        if (Letters.replaces((TextRenderer) (Object) this)) cir.setReturnValue(Letters.breakAt((TextRenderer) (Object) this, text, width));
    }
}
