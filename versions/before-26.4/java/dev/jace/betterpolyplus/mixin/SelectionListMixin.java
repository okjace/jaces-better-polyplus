package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.layouts.LayoutElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The selected row is an outline with a black box over it
@Mixin(AbstractSelectionList.class)
public class SelectionListMixin {
    private static final String SELECTION = "extractSelection(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;I)V";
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

    @Inject(method = "extractItem", at = @At("HEAD"))
    private void betterpolyplus$rowCard(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, @Coerce LayoutElement entry, CallbackInfo ci) {
        // The selected row draws its own
        Object selected = ((AbstractSelectionList<?>) (Object) this).getSelected();
        if (LobbyBar.stylesWidgets() && selected != entry) LobbyWidgets.row(graphics, entry);
    }
}
