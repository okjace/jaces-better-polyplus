package dev.jace.betterpolyplus;

import com.mojang.blaze3d.font.GlyphInfo;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Style;

/** Lets text be written with glyphs that were picked beforehand. */
public interface TextPass {
    boolean betterpolyplus$accept(int index, Style style, BakedGlyph glyph, GlyphInfo info);

    /** Whether the text being drawn has a shadow, which is drawn before it in a pass of its own. */
    final class State {
        public static boolean shadowed;

        private State() {
        }
    }
}
