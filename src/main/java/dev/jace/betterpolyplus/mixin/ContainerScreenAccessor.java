package dev.jace.betterpolyplus.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
// Named apart from MenuInset, which every screen has too
public interface ContainerScreenAccessor {
    @Accessor("leftPos")
    int betterpolyplus$imageLeft();

    @Accessor("topPos")
    int betterpolyplus$imageTop();

    @Accessor("imageWidth")
    int betterpolyplus$imageWidth();

    @Accessor("imageHeight")
    int betterpolyplus$imageHeight();
}
