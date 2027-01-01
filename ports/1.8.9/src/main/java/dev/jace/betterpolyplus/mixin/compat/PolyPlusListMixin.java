package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.jace.betterpolyplus.LobbyBar;
import net.minecraft.client.gui.widget.ListWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// PolyPlus cuts off rows by the window, which is wrong for a list that was moved. Its look isn't needed there either
@Mixin(value = ListWidget.class, priority = 1500)
public class PolyPlusListMixin {
    @ModifyReturnValue(method = "polyplus$modern", at = @At("RETURN"), remap = false)
    private boolean betterpolyplus$own(boolean modern) {
        return modern && !LobbyBar.stylesWidgets();
    }
}
