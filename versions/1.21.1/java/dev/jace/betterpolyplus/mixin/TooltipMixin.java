package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// Later versions draw a sprite here, which reaches 12 pixels past the text
@Mixin(TooltipRenderUtil.class)
public class TooltipMixin {
    @Unique
    private static final ResourceLocation betterpolyplus$BACKGROUND = ResourceLocation.withDefaultNamespace("tooltip/background");

    @WrapMethod(method = "renderTooltipBackground")
    private static void betterpolyplus$panel(GuiGraphics graphics, int x, int y, int width, int height, int z, Operation<Void> original) {
        if (!GameStyle.sprite(graphics, betterpolyplus$BACKGROUND, x - 12, y - 12, width + 24, height + 24, -1)) original.call(graphics, x, y, width, height, z);
    }
}
