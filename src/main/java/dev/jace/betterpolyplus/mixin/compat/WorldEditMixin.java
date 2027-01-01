package dev.jace.betterpolyplus.mixin.compat;

import dev.jace.betterpolyplus.HostedWorld;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// While a world is open, the World panel decides who may use WorldEdit, whether or not cheats are on
@Pseudo
@Mixin(targets = {
    "com.sk89q.worldedit.fabric.internal.FabricPermissionsProvider",
    "com.sk89q.worldedit.fabric.internal.LuckoFabricPermissionsProvider",
    "com.sk89q.worldedit.coremc.internal.VanillaPermissionsProvider"
}, remap = false)
public class WorldEditMixin {
    @Inject(method = "hasPermission", at = @At("HEAD"), cancellable = true)
    private void betterpolyplus$picked(ServerPlayer player, String permission, CallbackInfoReturnable<Boolean> ci) {
        Boolean allowed = HostedWorld.mayBuild(player.getUUID());
        if (allowed != null) ci.setReturnValue(allowed);
    }
}
