package dev.jace.betterpolyplus.mixin.compat;

import androidx.compose.runtime.Composer;
import com.llamalad7.mixinextras.sugar.Local;
import dev.jace.betterpolyplus.Calls;
import org.polyfrost.polyplus.client.gui.lobbysocial.SocialPerson;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A Call button at the end of every friend's row. Always there, unlike PolyPlus's own buttons, which appear on
// hover: being last, it doesn't move when they do
@Mixin(targets = "org.polyfrost.polyplus.client.gui.lobbysocial.SocialRowsKt", remap = false)
public class CallButtonsMixin {
    @Inject(
        method = "RosterRow",
        at = @At(value = "INVOKE", target = "Landroidx/compose/runtime/Composer;endNode()V", ordinal = 0),
        slice = @Slice(from = @At(value = "INVOKE", target = "name=/^RowActions-/"))
    )
    private static void betterpolyplus$call(CallbackInfo ci, @Local(argsOnly = true) SocialPerson person, @Local(ordinal = 2) long ink, @Local(argsOnly = true) Composer composer) {
        Calls.FriendButton(person.getId(), person.getName(), !person.getOnline() && person.getPresenceKnown(), ink, composer, 0);
    }
}
