package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// The selected row is an outline with a black box over it
@Pseudo
@Mixin(targets = "com.terraformersmc.modmenu.gui.widget.ModListWidget")
public class ModListMixin {
    private static final String SELECTION = "extractSelection(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lcom/terraformersmc/modmenu/gui/widget/entries/ModListEntry;I)V";
    private static final String FILL = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V";

    @WrapOperation(method = SELECTION, at = @At(value = "INVOKE", target = FILL, ordinal = 0))
    private void betterpolyplus$highlight(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int color, Operation<Void> original) {
        if (LobbyBar.stylesWidgets()) LobbyWidgets.selection(graphics, left, top, right, bottom);
        else original.call(graphics, left, top, right, bottom, color);
    }

    @WrapOperation(method = SELECTION, at = @At(value = "INVOKE", target = FILL, ordinal = 1))
    private void betterpolyplus$noBlackBox(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int color, Operation<Void> original) {
        if (!LobbyBar.stylesWidgets()) original.call(graphics, left, top, right, bottom, color);
    }
}
