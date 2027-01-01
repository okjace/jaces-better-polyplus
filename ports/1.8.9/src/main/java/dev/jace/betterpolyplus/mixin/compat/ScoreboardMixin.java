package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.gui.GameGui;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The game fills every line separately, from the last one up, which become one box here
@Mixin(value = GameGui.class, priority = 500)
public class ScoreboardMixin {
    @Unique
    private boolean betterpolyplus$boxed;

    @Inject(method = "renderScoreboardObjective", at = @At("HEAD"))
    private void betterpolyplus$start(CallbackInfo ci) {
        betterpolyplus$boxed = false;
    }

    @WrapOperation(method = "renderScoreboardObjective", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GameGui;fill(IIIII)V"))
    private void betterpolyplus$box(int left, int top, int right, int bottom, int color, Operation<Void> original, @Local(argsOnly = true) ScoreboardObjective objective) {
        if (!BetterPolyPlusConfig.getStyleChat()) {
            original.call(left, top, right, bottom, color);
            return;
        }
        if (betterpolyplus$boxed) return;
        betterpolyplus$boxed = true;
        long lines = objective.getScoreboard().getScores(objective).stream().filter(score -> score.getOwner() != null && !score.getOwner().startsWith("#")).limit(15).count();
        GameStyle.scoreboard(left, bottom - (int) (lines + 1) * (bottom - top) - 1, right, bottom);
    }
}
