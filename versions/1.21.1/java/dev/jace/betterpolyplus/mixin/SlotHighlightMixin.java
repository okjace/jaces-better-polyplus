package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.jace.betterpolyplus.Game;
import dev.jace.betterpolyplus.GameStyle;
import dev.jace.betterpolyplus.ServerMenus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// Later versions draw a sprite here, which reaches 4 pixels past the slot and which servers can hide
@Mixin(AbstractContainerScreen.class)
public class SlotHighlightMixin {
    @Unique
    private static final ResourceLocation betterpolyplus$HIGHLIGHT = ResourceLocation.withDefaultNamespace("container/slot_highlight_front");

    @WrapMethod(method = "renderSlotHighlight")
    private static void betterpolyplus$highlight(GuiGraphics graphics, int x, int y, int z, Operation<Void> original) {
        Screen screen = Game.screen();
        if (screen != null && ServerMenus.INSTANCE.drawsWindow(screen)) return;
        if (!GameStyle.sprite(graphics, betterpolyplus$HIGHLIGHT, x - 4, y - 4, 24, 24, -1)) original.call(graphics, x, y, z);
    }
}
