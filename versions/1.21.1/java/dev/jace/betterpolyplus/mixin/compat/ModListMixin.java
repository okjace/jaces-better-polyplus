package dev.jace.betterpolyplus.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

// Mod Menu draws its rows without the game's own list code. The selected one is an outline with a black box over it
@Pseudo
@Mixin(targets = "com.terraformersmc.modmenu.gui.widget.ModListWidget")
public class ModListMixin {
    @ModifyExpressionValue(method = "renderListItems", at = @At(value = "INVOKE", target = "Lcom/terraformersmc/modmenu/gui/widget/ModListWidget;isSelectedItem(I)Z"))
    private boolean betterpolyplus$noOutline(boolean selected) {
        return selected && !LobbyBar.stylesWidgets();
    }

    @WrapOperation(method = "renderListItems", at = @At(value = "INVOKE", target = "Lcom/terraformersmc/modmenu/gui/widget/entries/ModListEntry;render(Lnet/minecraft/client/gui/GuiGraphics;IIIIIIIZF)V"))
    private void betterpolyplus$rowCard(@Coerce Object entry, GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float delta, Operation<Void> original) {
        if (LobbyBar.stylesWidgets()) {
            if (((AbstractSelectionList<?>) (Object) this).getSelected() == entry) LobbyWidgets.selection(graphics, left - 2, top - 2, left - 2 + width, top + height + 2);
            else LobbyWidgets.row(graphics, entry, left - 2, top - 2, width, height + 4);
        }
        original.call(entry, graphics, index, top, left, width, height, mouseX, mouseY, hovered, delta);
    }
}
