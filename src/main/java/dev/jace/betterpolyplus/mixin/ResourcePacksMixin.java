package dev.jace.betterpolyplus.mixin;

import dev.jace.betterpolyplus.CorePack;
import java.util.List;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Late, so packs other mods add end up below
@Mixin(value = ReloadableResourceManager.class, priority = 2000)
public class ResourcePacksMixin {
    @Shadow
    @Final
    private PackType type;

    @ModifyVariable(method = "createReload", at = @At("HEAD"), argsOnly = true)
    private List<PackResources> betterpolyplus$addTextures(List<PackResources> packs) {
        return type == PackType.CLIENT_RESOURCES ? CorePack.addTo(packs) : packs;
    }
}
