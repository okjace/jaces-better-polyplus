package dev.jace.betterpolyplus.mixin.compat;

import androidx.compose.runtime.Composer;
import kotlin.Unit;
import kotlin.jvm.functions.Function2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "org.polyfrost.polyplus.client.gui.SocialHostFlowKt", remap = false)
public interface HostRowInvoker {
    @Invoker("FormRow")
    static void betterpolyplus$row(String label, Function2<? super Composer, ? super Integer, Unit> content, Composer composer, int changed) {
        throw new AssertionError();
    }
}
