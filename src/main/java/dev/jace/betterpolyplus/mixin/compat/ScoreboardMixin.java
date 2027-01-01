package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// Vanilla fills the title and the lines separately, which become one box here
@Mixin(Hud.class)
public class ScoreboardMixin {
    private static final String FILL = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V";

    @Unique
    private int betterpolyplus$boardTop;

    @WrapOperation(method = "displayScoreboardSidebar", at = @At(value = "INVOKE", target = FILL, ordinal = 0))
    private void betterpolyplus$title(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int color, Operation<Void> original) {
        betterpolyplus$boardTop = top;
        if (!BetterPolyPlusConfig.getStyleChat()) original.call(graphics, left, top, right, bottom, color);
    }

    @WrapOperation(method = "displayScoreboardSidebar", at = @At(value = "INVOKE", target = FILL, ordinal = 1))
    private void betterpolyplus$lines(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int color, Operation<Void> original) {
        if (BetterPolyPlusConfig.getStyleChat()) GameStyle.scoreboard(graphics, left, betterpolyplus$boardTop, right, bottom);
        else original.call(graphics, left, top, right, bottom, color);
    }
}
