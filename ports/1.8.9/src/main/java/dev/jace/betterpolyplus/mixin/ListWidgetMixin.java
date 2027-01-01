package dev.jace.betterpolyplus.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.menu.options.ControlsListWidget;
import net.minecraft.client.gui.screen.menu.options.LanguageOptionsScreen;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.jace.betterpolyplus.LobbyBar;
import dev.jace.betterpolyplus.LobbyWidgets;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.gui.widget.ListWidget;
import net.minecraft.client.gui.widget.OptionListWidget;
import net.minecraft.client.render.vertex.Tesselator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// Goes around PolyPlus's own hooks into the same places
@Mixin(value = ListWidget.class, priority = 1500)
public abstract class ListWidgetMixin {
    private static final String DRAW = "Lnet/minecraft/client/render/vertex/Tesselator;end()V";

    @Shadow
    protected int width;

    @Shadow
    protected int minY;

    @Shadow
    protected int maxY;

    @Shadow
    protected int minX;

    @Shadow
    protected float scrollAmount;

    @Shadow
    @Final
    protected int entryHeight;

    @Shadow
    protected boolean renderSelectionHighlight;

    @Shadow
    public abstract int getRowWidth();

    @Shadow
    protected abstract int getScrollbarPosition();

    @Shadow
    protected abstract int getHeight();

    @Shadow
    public abstract int getMaxScroll();

    @Shadow
    protected abstract boolean isEntrySelected(int index);

    // The dirt behind the list and the shades along its top and bottom
    @WrapOperation(method = "render", at = {@At(value = "INVOKE", target = DRAW, ordinal = 0), @At(value = "INVOKE", target = DRAW, ordinal = 1), @At(value = "INVOKE", target = DRAW, ordinal = 2)})
    private void betterpolyplus$noDirt(Tesselator tesselator, Operation<Void> original) {
        if (LobbyBar.stylesWidgets()) {
            tesselator.getBuffer().end();
            tesselator.getBuffer().clear();
        } else {
            original.call(tesselator);
        }
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/ListWidget;renderHoleBackground(IIII)V"))
    private void betterpolyplus$noEdges(ListWidget list, int top, int bottom, int topAlpha, int bottomAlpha, Operation<Void> original) {
        if (!LobbyBar.stylesWidgets()) original.call(list, top, bottom, topAlpha, bottomAlpha);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/ListWidget;renderList(IIII)V"))
    private void betterpolyplus$cutRows(ListWidget list, int x, int y, int mouseX, int mouseY, Operation<Void> original) {
        betterpolyplus$cut(() -> original.call(list, x, y, mouseX, mouseY));
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/ListWidget;renderHeader(IILnet/minecraft/client/render/vertex/Tesselator;)V"))
    private void betterpolyplus$cutHeader(ListWidget list, int x, int y, Tesselator tesselator, Operation<Void> original) {
        betterpolyplus$cut(() -> original.call(list, x, y, tesselator));
    }

    // What sticks out of the list used to be hidden by the dirt around it
    @Unique
    private void betterpolyplus$cut(Runnable draw) {
        if (!LobbyBar.stylesWidgets()) {
            draw.run();
            return;
        }
        LobbyBar.cut(minY, maxY, draw);
    }

    @WrapOperation(method = "renderList", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/ListWidget;renderEntry(IIIIII)V"))
    private void betterpolyplus$rowCard(ListWidget list, int index, int x, int y, int height, int mouseX, int mouseY, Operation<Void> original) {
        if (LobbyBar.stylesWidgets() && y <= maxY && y + height >= minY) {
            int row = getRowWidth();
            int left = minX + width / 2 - row / 2;
            int top = y - 2;
            // The languages are written close to the top of their rows
            if (Minecraft.getInstance().screen instanceof LanguageOptionsScreen) top -= 2;
            int tall = height + 4;
            if (list instanceof ControlsListWidget keys) {
                // As tall as the buttons on them
                top++;
                tall += 2;
                // Their names start left of the row
                int names = Math.min(left, x + 86 - keys.maxKeyNameLength);
                row += left - names;
                left = names;
            }
            if (renderSelectionHighlight && isEntrySelected(index)) LobbyWidgets.selection(left, top, row, tall);
            else if (betterpolyplus$isCard(list, index)) LobbyWidgets.card(left, top, row, tall);
        }
        original.call(list, index, x, y, height, mouseX, mouseY);
    }

    // Rows made of wide buttons already are cards, and headings are just text
    @Unique
    private static boolean betterpolyplus$isCard(ListWidget list, int index) {
        if (list instanceof OptionListWidget) return false;
        if (!(list instanceof EntryListWidget entries)) return true;
        String kind = entries.getEntry(index).getClass().getName();
        return !kind.contains("Category") && !kind.endsWith("Header") && !(entries.getEntry(index) instanceof ControlsListWidget.CategoryEntry);
    }

    @ModifyExpressionValue(method = "renderList", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/ListWidget;isEntrySelected(I)Z"))
    private boolean betterpolyplus$noOutline(boolean selected) {
        return selected && !LobbyBar.stylesWidgets();
    }

    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/ListWidget;getMaxScroll()I"))
    private int betterpolyplus$scrollbar(int hidden) {
        if (hidden <= 0 || !LobbyBar.stylesWidgets()) return hidden;
        int room = maxY - minY;
        int length = Math.clamp((long) room * room / getHeight(), Math.min(32, room - 8), Math.max(32, room - 8));
        int top = Math.max(minY, (int) scrollAmount * (room - length) / hidden + minY);
        LobbyWidgets.scrollbar(getScrollbarPosition(), top, length);
        return 0;
    }
}
