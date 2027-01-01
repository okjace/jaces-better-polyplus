package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.BetterPolyPlusConfig;
import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(InventoryMenuScreen.class)
public class SlotHighlightMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/game/inventory/InventoryMenuScreen;fillGradient(IIIIII)V"))
    private void betterpolyplus$highlight(InventoryMenuScreen screen, int left, int top, int right, int bottom, int from, int to, Operation<Void> original) {
        if (BetterPolyPlusConfig.getStyleInventories()) GameStyle.slotHighlight(left, top, screen.drawOffset);
        else original.call(screen, left, top, right, bottom, from, to);
    }
}
