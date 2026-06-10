package dev.bloodlust.client.mixin.sodium;

import dev.bloodlust.client.BloodLustClient;
import net.caffeinemc.mods.sodium.client.render.frapi.render.ItemRenderContext;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Mixin to intercept Sodium's item rendering and apply fullbright.
 */
@Mixin(value = ItemRenderContext.class, remap = false)
public class SodiumItemRenderContextMixin {

    @ModifyVariable(
            method = "renderItem",
            at = @At("HEAD"),
            ordinal = 0,
            argsOnly = true,
            require = 0
    )
    private int bloodlust_modifyLight(int light) {
        if (BloodLustClient.isBloodMoonActive() && BloodLustClient.shouldCurrentItemGlow()) {
            return LightmapTextureManager.MAX_LIGHT_COORDINATE;
        }
        return light;
    }
}
