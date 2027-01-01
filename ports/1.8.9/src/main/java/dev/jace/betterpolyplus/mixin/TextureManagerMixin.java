package dev.jace.betterpolyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.jace.betterpolyplus.GameStyle;
import net.minecraft.client.render.texture.TextureManager;
import net.minecraft.resource.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TextureManager.class)
public class TextureManagerMixin {
    @WrapOperation(method = "bind", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/texture/TextureUtil;bind(I)V"))
    private void betterpolyplus$picked(int id, Operation<Void> original, @Local(argsOnly = true) Identifier texture) {
        original.call(id);
        GameStyle.picked(texture, id);
    }
}
